package dev.hitmanog1.chunkclaim;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.command.PluginCommand;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.List;

public final class ChunkClaimPlugin extends JavaPlugin {
    static final String PREFIX = ChatColor.DARK_GRAY + "[" + ChatColor.AQUA + "ChunkClaim" + ChatColor.DARK_GRAY + "] ";
    private ClaimManager claimManager;
    private NamespacedKey menuItemKey;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        menuItemKey = new NamespacedKey(this, "menu-item");
        claimManager = new ClaimManager(this);
        getServer().getPluginManager().registerEvents(new ClaimListener(this), this);
        getServer().getPluginManager().registerEvents(new ClaimMenuListener(this), this);
        PluginCommand command = getCommand("chunkclaim");
        if (command == null) {
            throw new IllegalStateException("chunkclaim command is missing from plugin.yml");
        }
        ClaimCommand handler = new ClaimCommand(this);
        command.setExecutor(handler);
        command.setTabCompleter(handler);
        getLogger().info("Enabled. Permission nodes are compatible with LuckPerms.");
    }

    ClaimManager claims() {
        return claimManager;
    }

    NamespacedKey menuItemKey() {
        return menuItemKey;
    }

    void reloadPlugin() {
        reloadConfig();
        claimManager.reload();
    }

    void openHome(Player player) {
        ClaimMenuHolder holder = new ClaimMenuHolder(player.getUniqueId(), ClaimMenuHolder.Menu.HOME);
        Inventory inventory = Bukkit.createInventory(holder, 27, ChatColor.DARK_AQUA + "✦  CHUNK CLAIM  ✦");
        holder.setInventory(inventory);
        fillFrame(inventory);

        Claim claim = claims().get(player.getLocation().getChunk());
        boolean hasClaim = claim != null;
        boolean owner = hasClaim && claim.ownerId().equals(player.getUniqueId());
        boolean trusted = hasClaim && claim.isTrusted(player.getUniqueId());

        inventory.setItem(4, item(Material.MAP, ChatColor.AQUA + "" + ChatColor.BOLD + "Dein aktueller Chunk",
                ChatColor.GRAY + "Welt: " + ChatColor.WHITE + player.getWorld().getName(),
                ChatColor.GRAY + "Chunk: " + ChatColor.WHITE + player.getLocation().getChunk().getX()
                        + ", " + player.getLocation().getChunk().getZ(),
                hasClaim ? ChatColor.GRAY + "Besitzer: " + ChatColor.WHITE + claim.ownerName()
                        : ChatColor.GREEN + "Noch nicht beansprucht"));

        if (!hasClaim) {
            int price = Math.max(0, getConfig().getInt("claim.cost.diamonds", 10));
            inventory.setItem(11, item(Material.DIAMOND, ChatColor.GREEN + "" + ChatColor.BOLD + "Chunk beanspruchen",
                    ChatColor.GRAY + "Preis: " + ChatColor.AQUA + price + " Diamanten",
                    ChatColor.GRAY + "Die Kosten werden beim Beanspruchen abgezogen.",
                    ChatColor.YELLOW + "Klicken zum Beanspruchen"));
        } else if (owner || player.hasPermission("chunkclaim.admin")) {
            inventory.setItem(11, item(Material.GOLDEN_SHOVEL, ChatColor.GOLD + "" + ChatColor.BOLD + "Chunk aufgeben",
                    ChatColor.GRAY + "Entfernt den Schutz für diesen Chunk.",
                    ChatColor.YELLOW + "Klicken zum Aufgeben"));
        } else {
            inventory.setItem(11, item(Material.BARRIER, ChatColor.RED + "" + ChatColor.BOLD + "Beanspruchen nicht möglich",
                    ChatColor.GRAY + (trusted ? "Du bist diesem Chunk vertraut." : "Dieser Chunk gehört " + claim.ownerName() + ".")));
        }

        inventory.setItem(13, item(Material.PLAYER_HEAD, ChatColor.LIGHT_PURPLE + "" + ChatColor.BOLD + "Vertrauen verwalten",
                ChatColor.GRAY + "Spieler: " + (hasClaim ? claim.trusted().size() : 0),
                ChatColor.GRAY + "Nutze " + ChatColor.WHITE + "/chunkclaim trust <Spieler>",
                ChatColor.GRAY + "oder " + ChatColor.WHITE + "/chunkclaim untrust <Spieler>"));
        inventory.setItem(15, item(Material.SHIELD, ChatColor.BLUE + "" + ChatColor.BOLD + "Schutz-Einstellungen",
                ChatColor.GRAY + "Lege fest, was Besucher dürfen.",
                ChatColor.GRAY + "Nur Besitzer und Admins können ändern.",
                ChatColor.YELLOW + "Klicken zum Öffnen"));
        inventory.setItem(22, item(Material.BOOK, ChatColor.WHITE + "" + ChatColor.BOLD + "Befehle",
                ChatColor.GRAY + "/chunkclaim — Menü öffnen",
                ChatColor.GRAY + "/chunkclaim claim — Chunk beanspruchen",
                ChatColor.GRAY + "/chunkclaim list — Deine Chunks anzeigen"));
        player.openInventory(inventory);
    }

    void openFlags(Player player) {
        Claim claim = claims().get(player.getLocation().getChunk());
        if (claim == null || (!claim.ownerId().equals(player.getUniqueId()) && !player.hasPermission("chunkclaim.admin"))) {
            player.sendMessage(PREFIX + ChatColor.RED + "Nur der Besitzer kann diese Einstellungen ändern.");
            return;
        }
        ClaimMenuHolder holder = new ClaimMenuHolder(player.getUniqueId(), ClaimMenuHolder.Menu.FLAGS);
        Inventory inventory = Bukkit.createInventory(holder, 27, ChatColor.DARK_BLUE + "✦  CHUNK-SCHUTZ  ✦");
        holder.setInventory(inventory);
        fillFrame(inventory);
        int[] slots = {10, 11, 12, 14, 15, 16};
        Claim.Flag[] flags = Claim.Flag.values();
        Material[] icons = {Material.IRON_PICKAXE, Material.LEVER, Material.CHEST,
                Material.OAK_DOOR, Material.IRON_SWORD, Material.TNT};
        for (int index = 0; index < flags.length; index++) {
            Claim.Flag flag = flags[index];
            boolean enabled = claim.isAllowed(flag);
            inventory.setItem(slots[index], item(enabled ? Material.LIME_DYE : Material.GRAY_DYE,
                    (enabled ? ChatColor.GREEN : ChatColor.RED) + "" + ChatColor.BOLD + flag.title(),
                    ChatColor.GRAY + flag.description(),
                    ChatColor.GRAY + "Status: " + (enabled ? ChatColor.GREEN + "Erlaubt" : ChatColor.RED + "Gesperrt"),
                    ChatColor.YELLOW + "Klicken zum Umschalten"));
            inventory.getItem(slots[index]).setType(enabled ? icons[index] : Material.GRAY_DYE);
        }
        inventory.setItem(22, item(Material.ARROW, ChatColor.YELLOW + "Zurück"));
        player.openInventory(inventory);
    }

    void openUnclaimConfirmation(Player player) {
        ClaimMenuHolder holder = new ClaimMenuHolder(player.getUniqueId(), ClaimMenuHolder.Menu.CONFIRM_UNCLAIM);
        Inventory inventory = Bukkit.createInventory(holder, 27, ChatColor.DARK_RED + "✦  CHUNK AUFGEBEN?  ✦");
        holder.setInventory(inventory);
        fillFrame(inventory);
        inventory.setItem(11, item(Material.LIME_DYE, ChatColor.GREEN + "" + ChatColor.BOLD + "Ja, Chunk aufgeben",
                ChatColor.GRAY + "Der Schutz wird sofort entfernt."));
        inventory.setItem(15, item(Material.RED_DYE, ChatColor.RED + "" + ChatColor.BOLD + "Abbrechen",
                ChatColor.GRAY + "Dein Claim bleibt bestehen."));
        player.openInventory(inventory);
    }

    private void fillFrame(Inventory inventory) {
        ItemStack pane = item(Material.BLACK_STAINED_GLASS_PANE, " ");
        for (int slot = 0; slot < inventory.getSize(); slot++) {
            if (slot < 9 || slot >= 18 || slot % 9 == 0 || slot % 9 == 8) {
                inventory.setItem(slot, pane);
            }
        }
        inventory.setItem(0, item(Material.CYAN_STAINED_GLASS_PANE, " "));
        inventory.setItem(8, item(Material.CYAN_STAINED_GLASS_PANE, " "));
        inventory.setItem(18, item(Material.CYAN_STAINED_GLASS_PANE, " "));
        inventory.setItem(26, item(Material.CYAN_STAINED_GLASS_PANE, " "));
    }

    ItemStack item(Material material, String name, String... lore) {
        ItemStack stack = new ItemStack(material);
        ItemMeta meta = stack.getItemMeta();
        if (meta != null) {
            meta.setDisplayName(name);
            meta.setLore(List.of(lore));
            meta.getPersistentDataContainer().set(menuItemKey, org.bukkit.persistence.PersistentDataType.BYTE, (byte) 1);
            stack.setItemMeta(meta);
        }
        return stack;
    }
}
