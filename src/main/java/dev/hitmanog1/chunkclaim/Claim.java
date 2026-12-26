package dev.hitmanog1.chunkclaim;

import java.util.EnumMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

final class Claim {
    enum Flag {
        BUILD("allow-build", "Bauen erlauben", "Dürfen Nicht-Vertraute Blöcke platzieren und abbauen?"),
        INTERACT("allow-interact", "Interaktionen erlauben", "Dürfen Nicht-Vertraute Schalter und andere Blöcke benutzen?"),
        CONTAINERS("allow-containers", "Container erlauben", "Dürfen Nicht-Vertraute Truhen und andere Container öffnen?"),
        DOORS("allow-doors", "Türen erlauben", "Dürfen Nicht-Vertraute Türen, Tore und Falltüren benutzen?"),
        PVP("allow-pvp", "PvP erlauben", "Dürfen Nicht-Vertraute in diesem Chunk kämpfen?"),
        EXPLOSIONS("allow-explosions", "Explosionen erlauben", "Dürfen Explosionen Blöcke in diesem Chunk zerstören?");

        private final String configKey;
        private final String title;
        private final String description;

        Flag(String configKey, String title, String description) {
            this.configKey = configKey;
            this.title = title;
            this.description = description;
        }

        String configKey() {
            return configKey;
        }

        String title() {
            return title;
        }

        String description() {
            return description;
        }
    }

    private final UUID ownerId;
    private final String ownerName;
    private final Set<UUID> trusted = new HashSet<>();
    private final Map<Flag, Boolean> flags = new EnumMap<>(Flag.class);

    Claim(UUID ownerId, String ownerName, Map<Flag, Boolean> defaults) {
        this.ownerId = ownerId;
        this.ownerName = ownerName;
        flags.putAll(defaults);
    }

    UUID ownerId() {
        return ownerId;
    }

    String ownerName() {
        return ownerName;
    }

    Set<UUID> trusted() {
        return trusted;
    }

    boolean isTrusted(UUID playerId) {
        return trusted.contains(playerId);
    }

    boolean isAllowed(Flag flag) {
        return flags.getOrDefault(flag, false);
    }

    void setAllowed(Flag flag, boolean allowed) {
        flags.put(flag, allowed);
    }

    Map<Flag, Boolean> flags() {
        return flags;
    }
}
