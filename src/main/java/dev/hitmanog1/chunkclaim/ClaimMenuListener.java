package dev.hitmanog1.chunkclaim;

import org.bukkit.ChatColor;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;

final class ClaimMenuListener implements Listener {
    private final ChunkClaimPlugin plugin;

    ClaimMenuListener(ChunkClaimPlugin plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onMenuClick(InventoryClickEvent event) {
        if (!(event.getView().getTopInventory().getHolder() instanceof ClaimMenuHolder holder)) {
            return;
        }
        event.setCancelled(true);
        if (!(event.getWhoClicked() instanceof Player player)
                || !holder.viewerId().equals(player.getUniqueId())
                || event.getClickedInventory() != event.getView().getTopInventory()) {
            return;
        }

        int slot = event.getRawSlot();
        if (holder.menu() == ClaimMenuHolder.Menu.HOME) {
            if (slot == 11) {
                Claim claim = plugin.claims().get(player.getLocation().getChunk());
                if (claim == null) {
                    player.performCommand("chunkclaim claim");
                    plugin.openHome(player);
                } else if (claim.ownerId().equals(player.getUniqueId()) || player.hasPermission("chunkclaim.admin")) {
                    plugin.openUnclaimConfirmation(player);
                }
            } else if (slot == 15) {
                plugin.openFlags(player);
            } else if (slot == 13) {
                player.closeInventory();
                player.sendMessage(ChunkClaimPlugin.PREFIX + ChatColor.YELLOW
                        + "Nutze /chunkclaim trust <Spieler> oder /chunkclaim untrust <Spieler>.");
            }
        } else if (holder.menu() == ClaimMenuHolder.Menu.CONFIRM_UNCLAIM) {
            if (slot == 11) {
                player.closeInventory();
                player.performCommand("chunkclaim unclaim confirm");
            } else if (slot == 15) {
                plugin.openHome(player);
            }
        } else if (holder.menu() == ClaimMenuHolder.Menu.FLAGS) {
            if (slot == 22) {
                plugin.openHome(player);
                return;
            }
            int[] slots = {10, 11, 12, 14, 15, 16};
            Claim claim = plugin.claims().get(player.getLocation().getChunk());
            if (claim == null || (!claim.ownerId().equals(player.getUniqueId()) && !player.hasPermission("chunkclaim.admin"))) {
                player.closeInventory();
                player.sendMessage(ChunkClaimPlugin.PREFIX + ChatColor.RED + "Du bist nicht mehr Besitzer dieses Chunks.");
                return;
            }
            Claim.Flag[] flags = Claim.Flag.values();
            for (int index = 0; index < slots.length; index++) {
                if (slots[index] == slot) {
                    Claim.Flag flag = flags[index];
                    claim.setAllowed(flag, !claim.isAllowed(flag));
                    plugin.claims().save();
                    plugin.openFlags(player);
                    return;
                }
            }
        }
    }
}
