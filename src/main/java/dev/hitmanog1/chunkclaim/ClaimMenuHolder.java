package dev.hitmanog1.chunkclaim;

import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;

import java.util.UUID;

final class ClaimMenuHolder implements InventoryHolder {
    enum Menu {
        HOME,
        FLAGS,
        CONFIRM_UNCLAIM
    }

    private final UUID viewerId;
    private final Menu menu;
    private Inventory inventory;

    ClaimMenuHolder(UUID viewerId, Menu menu) {
        this.viewerId = viewerId;
        this.menu = menu;
    }

    UUID viewerId() {
        return viewerId;
    }

    Menu menu() {
        return menu;
    }

    void setInventory(Inventory inventory) {
        this.inventory = inventory;
    }

    @Override
    public Inventory getInventory() {
        return inventory;
    }
}
