package dev.hitmanog1.chunkclaim;

import org.bukkit.block.Block;
import org.bukkit.block.Container;
import org.bukkit.block.data.Openable;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockExplodeEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityExplodeEvent;
import org.bukkit.event.player.PlayerBucketEmptyEvent;
import org.bukkit.event.player.PlayerBucketFillEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;

final class ClaimListener implements Listener {
    private final ChunkClaimPlugin plugin;

    ClaimListener(ChunkClaimPlugin plugin) {
        this.plugin = plugin;
    }

    @EventHandler(ignoreCancelled = true)
    public void onBreak(BlockBreakEvent event) {
        protect(event.getPlayer(), event.getBlock(), Claim.Flag.BUILD, event);
    }

    @EventHandler(ignoreCancelled = true)
    public void onPlace(BlockPlaceEvent event) {
        protect(event.getPlayer(), event.getBlockPlaced(), Claim.Flag.BUILD, event);
    }

    @EventHandler(ignoreCancelled = true)
    public void onInteract(PlayerInteractEvent event) {
        if (event.getHand() != EquipmentSlot.HAND || event.getClickedBlock() == null) {
            return;
        }
        Block block = event.getClickedBlock();
        Claim.Flag flag = block.getState() instanceof Container ? Claim.Flag.CONTAINERS
                : block.getBlockData() instanceof Openable ? Claim.Flag.DOORS : Claim.Flag.INTERACT;
        protect(event.getPlayer(), block, flag, event);
    }

    @EventHandler(ignoreCancelled = true)
    public void onBucketEmpty(PlayerBucketEmptyEvent event) {
        protect(event.getPlayer(), event.getBlockClicked().getRelative(event.getBlockFace()),
                Claim.Flag.BUILD, event);
    }

    @EventHandler(ignoreCancelled = true)
    public void onBucketFill(PlayerBucketFillEvent event) {
        protect(event.getPlayer(), event.getBlockClicked(), Claim.Flag.BUILD, event);
    }

    @EventHandler(ignoreCancelled = true)
    public void onPlayerDamage(EntityDamageByEntityEvent event) {
        Player attacker = event.getDamager() instanceof Player direct
                ? direct
                : event.getDamager() instanceof Projectile projectile && projectile.getShooter() instanceof Player shooter
                ? shooter : null;
        if (attacker == null || !(event.getEntity() instanceof Player victim)) {
            return;
        }
        Claim claim = plugin.claims().get(victim.getLocation().getChunk());
        if (claim != null && !allowed(claim, attacker, Claim.Flag.PVP)) {
            event.setCancelled(true);
            attacker.sendMessage(ChunkClaimPlugin.PREFIX + "PvP ist in diesem Chunk deaktiviert.");
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onEntityExplosion(EntityExplodeEvent event) {
        filterExplosion(event.blockList());
    }

    @EventHandler(ignoreCancelled = true)
    public void onBlockExplosion(BlockExplodeEvent event) {
        filterExplosion(event.blockList());
    }

    private void filterExplosion(java.util.List<Block> blocks) {
        blocks.removeIf(block -> {
            Claim claim = plugin.claims().get(block.getChunk());
            return claim != null && !claim.isAllowed(Claim.Flag.EXPLOSIONS);
        });
    }

    private void protect(Player player, Block block, Claim.Flag flag, org.bukkit.event.Cancellable event) {
        Claim claim = plugin.claims().get(block.getChunk());
        if (claim != null && !allowed(claim, player, flag)) {
            event.setCancelled(true);
            player.sendMessage(ChunkClaimPlugin.PREFIX + "Dieser Chunk ist geschützt.");
        }
    }

    private boolean allowed(Claim claim, Player player, Claim.Flag flag) {
        return player.hasPermission("chunkclaim.admin")
                || claim.ownerId().equals(player.getUniqueId())
                || claim.isTrusted(player.getUniqueId())
                || claim.isAllowed(flag);
    }
}
