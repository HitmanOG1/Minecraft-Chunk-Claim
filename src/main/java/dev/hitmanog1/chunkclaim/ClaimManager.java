package dev.hitmanog1.chunkclaim;

import org.bukkit.Chunk;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Base64;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

final class ClaimManager {
    record ChunkKey(String world, int x, int z) {
        static ChunkKey from(Chunk chunk) {
            return new ChunkKey(chunk.getWorld().getName(), chunk.getX(), chunk.getZ());
        }

        String storageKey() {
            String encodedWorld = Base64.getUrlEncoder().withoutPadding()
                    .encodeToString(world.getBytes(StandardCharsets.UTF_8));
            return encodedWorld + "|" + x + "|" + z;
        }
    }

    private final ChunkClaimPlugin plugin;
    private final File file;
    private final Map<ChunkKey, Claim> claims = new HashMap<>();

    ClaimManager(ChunkClaimPlugin plugin) {
        this.plugin = plugin;
        this.file = new File(plugin.getDataFolder(), "claims.yml");
        load();
    }

    Claim get(Chunk chunk) {
        return claims.get(ChunkKey.from(chunk));
    }

    Claim get(ChunkKey key) {
        return claims.get(key);
    }

    List<Map.Entry<ChunkKey, Claim>> ownedBy(UUID playerId) {
        List<Map.Entry<ChunkKey, Claim>> result = new ArrayList<>();
        claims.entrySet().stream()
                .filter(entry -> entry.getValue().ownerId().equals(playerId))
                .forEach(result::add);
        return result;
    }

    int claimCount(UUID playerId) {
        return (int) claims.values().stream()
                .filter(claim -> claim.ownerId().equals(playerId))
                .count();
    }

    boolean create(Chunk chunk, UUID ownerId, String ownerName) {
        ChunkKey key = ChunkKey.from(chunk);
        if (claims.containsKey(key)) {
            return false;
        }
        claims.put(key, new Claim(ownerId, ownerName, configuredDefaults()));
        save();
        return true;
    }

    boolean remove(Chunk chunk) {
        if (claims.remove(ChunkKey.from(chunk)) == null) {
            return false;
        }
        save();
        return true;
    }

    void save() {
        YamlConfiguration yaml = new YamlConfiguration();
        for (Map.Entry<ChunkKey, Claim> entry : claims.entrySet()) {
            String path = "claims." + entry.getKey().storageKey();
            Claim claim = entry.getValue();
            yaml.set(path + ".owner-id", claim.ownerId().toString());
            yaml.set(path + ".owner-name", claim.ownerName());
            yaml.set(path + ".trusted", claim.trusted().stream().map(UUID::toString).toList());
            for (Claim.Flag flag : Claim.Flag.values()) {
                yaml.set(path + ".flags." + flag.configKey(), claim.isAllowed(flag));
            }
        }
        try {
            yaml.save(file);
        } catch (IOException exception) {
            throw new IllegalStateException("Could not save claims.yml", exception);
        }
    }

    void reload() {
        claims.clear();
        load();
    }

    private void load() {
        if (!file.exists()) {
            return;
        }

        YamlConfiguration yaml = new YamlConfiguration();
        try {
            yaml.load(file);
        } catch (IOException | InvalidConfigurationException exception) {
            throw new IllegalStateException("Could not load claims.yml", exception);
        }

        ConfigurationSection section = yaml.getConfigurationSection("claims");
        if (section == null) {
            return;
        }
        for (String key : section.getKeys(false)) {
            ConfigurationSection data = section.getConfigurationSection(key);
            if (data == null) {
                continue;
            }
            try {
                String[] parts = key.split("\\|", -1);
                if (parts.length != 3) {
                    throw new IllegalArgumentException("Invalid chunk key: " + key);
                }
                UUID ownerId = UUID.fromString(data.getString("owner-id", ""));
                Claim claim = new Claim(ownerId, data.getString("owner-name", "Unbekannt"), configuredDefaults());
                for (String trustedId : data.getStringList("trusted")) {
                    claim.trusted().add(UUID.fromString(trustedId));
                }
                ConfigurationSection flagSection = data.getConfigurationSection("flags");
                if (flagSection != null) {
                    for (Claim.Flag flag : Claim.Flag.values()) {
                        if (flagSection.contains(flag.configKey())) {
                            claim.setAllowed(flag, flagSection.getBoolean(flag.configKey()));
                        }
                    }
                }
                String world = new String(Base64.getUrlDecoder().decode(parts[0]), StandardCharsets.UTF_8);
                ChunkKey chunkKey = new ChunkKey(world, Integer.parseInt(parts[1]), Integer.parseInt(parts[2]));
                claims.put(chunkKey, claim);
            } catch (IllegalArgumentException exception) {
                plugin.getLogger().warning("Skipping invalid claim entry '" + key + "': " + exception.getMessage());
            }
        }
    }

    private Map<Claim.Flag, Boolean> configuredDefaults() {
        Map<Claim.Flag, Boolean> defaults = new EnumMap<>(Claim.Flag.class);
        for (Claim.Flag flag : Claim.Flag.values()) {
            defaults.put(flag, plugin.getConfig().getBoolean("claim.flags." + flag.configKey(), false));
        }
        return defaults;
    }
}
