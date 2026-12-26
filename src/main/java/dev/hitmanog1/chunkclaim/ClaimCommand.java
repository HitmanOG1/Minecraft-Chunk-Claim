package dev.hitmanog1.chunkclaim;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Chunk;
import org.bukkit.Material;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.List;
import java.util.Locale;

final class ClaimCommand implements CommandExecutor, TabCompleter {
    private final ChunkClaimPlugin plugin;

    ClaimCommand(ChunkClaimPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!sender.hasPermission("chunkclaim.use")) {
            sender.sendMessage(ChunkClaimPlugin.PREFIX + ChatColor.RED + "Dafür hast du keine Berechtigung.");
            return true;
        }
        if (args.length == 0) {
            if (sender instanceof Player player) {
                plugin.openHome(player);
            } else {
                sendHelp(sender);
            }
            return true;
        }

        String subcommand = args[0].toLowerCase(Locale.ROOT);
        if (subcommand.equals("admin")) {
            return admin(sender, args);
        }
        if (!(sender instanceof Player player)) {
            sender.sendMessage(ChunkClaimPlugin.PREFIX + ChatColor.RED + "Dieser Befehl ist nur im Spiel verfügbar.");
            return true;
        }

        switch (subcommand) {
            case "claim" -> claim(player, player.getLocation().getChunk(), player, false);
            case "trust" -> trust(player, args, true);
            case "untrust" -> trust(player, args, false);
            case "unclaim" -> unclaim(player, args);
            case "settings" -> plugin.openFlags(player);
            case "list" -> list(player);
            case "help" -> sendHelp(sender);
            default -> sendHelp(sender);
        }
        return true;
    }

    private void claim(Player player, Chunk chunk, Player owner, boolean admin) {
        Claim existing = plugin.claims().get(chunk);
        if (existing != null) {
            player.sendMessage(ChunkClaimPlugin.PREFIX + ChatColor.RED + "Dieser Chunk gehört bereits " + existing.ownerName() + ".");
            return;
        }

        int maximum = Math.max(0, plugin.getConfig().getInt("claim.max-claims-per-player", 10));
        if (!admin && !player.hasPermission("chunkclaim.limit.unlimited")
                && maximum > 0 && plugin.claims().claimCount(owner.getUniqueId()) >= maximum) {
            player.sendMessage(ChunkClaimPlugin.PREFIX + ChatColor.RED + "Du hast dein Claim-Limit von " + maximum + " erreicht.");
            return;
        }

        int price = Math.max(0, plugin.getConfig().getInt("claim.cost.diamonds", 10));
        if (!admin && !charge(player, price)) {
            return;
        }
        if (!plugin.claims().create(chunk, owner.getUniqueId(), owner.getName())) {
            player.sendMessage(ChunkClaimPlugin.PREFIX + ChatColor.RED + "Dieser Chunk wurde gerade beansprucht.");
            return;
        }
        player.sendMessage(ChunkClaimPlugin.PREFIX + ChatColor.GREEN + "Chunk beansprucht! " + ChatColor.GRAY
                + "In " + player.getWorld().getName() + " bei " + chunk.getX() + ", " + chunk.getZ() + ".");
    }

    private boolean charge(Player player, int price) {
        if (price == 0) {
            return true;
        }
        boolean requireHand = plugin.getConfig().getBoolean("claim.cost.require-in-hand", true);
        if (requireHand) {
            ItemStack hand = player.getInventory().getItemInMainHand();
            if (hand.getType() != Material.DIAMOND || hand.getAmount() < price) {
                player.sendMessage(ChunkClaimPlugin.PREFIX + ChatColor.RED + "Halte mindestens " + price
                        + " Diamanten in deiner Haupthand.");
                return false;
            }
            if (hand.getAmount() == price) {
                player.getInventory().setItemInMainHand(null);
            } else {
                hand.setAmount(hand.getAmount() - price);
            }
            return true;
        }
        if (!player.getInventory().containsAtLeast(new ItemStack(Material.DIAMOND), price)) {
            player.sendMessage(ChunkClaimPlugin.PREFIX + ChatColor.RED + "Du brauchst " + price + " Diamanten im Inventar.");
            return false;
        }
        player.getInventory().removeItem(new ItemStack(Material.DIAMOND, price));
        return true;
    }

    private void trust(Player player, String[] args, boolean add) {
        if (args.length < 2) {
            player.sendMessage(ChunkClaimPlugin.PREFIX + ChatColor.YELLOW + "Verwendung: /chunkclaim "
                    + (add ? "trust" : "untrust") + " <Spieler>");
            return;
        }
        Claim claim = plugin.claims().get(player.getLocation().getChunk());
        if (claim == null || (!claim.ownerId().equals(player.getUniqueId()) && !player.hasPermission("chunkclaim.admin"))) {
            player.sendMessage(ChunkClaimPlugin.PREFIX + ChatColor.RED + "Du besitzt diesen Chunk nicht.");
            return;
        }
        Player target = Bukkit.getPlayerExact(args[1]);
        if (target == null) {
            player.sendMessage(ChunkClaimPlugin.PREFIX + ChatColor.RED + "Der Spieler muss online sein.");
            return;
        }
        if (target.getUniqueId().equals(claim.ownerId())) {
            player.sendMessage(ChunkClaimPlugin.PREFIX + ChatColor.RED + "Der Besitzer ist bereits berechtigt.");
            return;
        }
        boolean changed = add ? claim.trusted().add(target.getUniqueId()) : claim.trusted().remove(target.getUniqueId());
        if (!changed) {
            player.sendMessage(ChunkClaimPlugin.PREFIX + ChatColor.YELLOW
                    + (add ? "Dieser Spieler ist bereits vertraut." : "Dieser Spieler ist nicht vertraut."));
            return;
        }
        plugin.claims().save();
        player.sendMessage(ChunkClaimPlugin.PREFIX + ChatColor.GREEN + target.getName()
                + (add ? " kann diesen Chunk jetzt mitbenutzen." : " wurde aus dem Chunk entfernt."));
        target.sendMessage(ChunkClaimPlugin.PREFIX + ChatColor.AQUA + player.getName()
                + (add ? " hat dir Zugriff auf einen Chunk gegeben." : " hat deinen Chunk-Zugriff entfernt."));
    }

    private void unclaim(Player player, String[] args) {
        Claim claim = plugin.claims().get(player.getLocation().getChunk());
        if (claim == null || (!claim.ownerId().equals(player.getUniqueId()) && !player.hasPermission("chunkclaim.admin"))) {
            player.sendMessage(ChunkClaimPlugin.PREFIX + ChatColor.RED + "Hier gibt es keinen Chunk, den du aufgeben kannst.");
            return;
        }
        if (args.length < 2 || !args[1].equalsIgnoreCase("confirm")) {
            player.sendMessage(ChunkClaimPlugin.PREFIX + ChatColor.YELLOW + "Zum Bestätigen: /chunkclaim unclaim confirm");
            return;
        }
        plugin.claims().remove(player.getLocation().getChunk());
        player.sendMessage(ChunkClaimPlugin.PREFIX + ChatColor.GREEN + "Chunk-Schutz aufgehoben.");
    }

    private void list(Player player) {
        List<java.util.Map.Entry<ClaimManager.ChunkKey, Claim>> claims = plugin.claims().ownedBy(player.getUniqueId());
        player.sendMessage(ChunkClaimPlugin.PREFIX + ChatColor.AQUA + "Deine Chunks (" + claims.size() + "):");
        if (claims.isEmpty()) {
            player.sendMessage(ChatColor.GRAY + "  Du hast noch keine Chunks beansprucht.");
            return;
        }
        for (var entry : claims) {
            player.sendMessage(ChatColor.GRAY + "  " + ChatColor.WHITE + entry.getKey().world()
                    + ChatColor.DARK_GRAY + " — " + ChatColor.AQUA + entry.getKey().x() + ", " + entry.getKey().z());
        }
    }

    private boolean admin(CommandSender sender, String[] args) {
        if (!sender.hasPermission("chunkclaim.admin")) {
            sender.sendMessage(ChunkClaimPlugin.PREFIX + ChatColor.RED + "Dafür hast du keine Berechtigung.");
            return true;
        }
        if (args.length < 2) {
            sender.sendMessage(ChatColor.YELLOW + "Admin: /chunkclaim admin <claim|unclaim|reload|info>");
            return true;
        }
        switch (args[1].toLowerCase(Locale.ROOT)) {
            case "reload" -> {
                plugin.reloadPlugin();
                sender.sendMessage(ChunkClaimPlugin.PREFIX + ChatColor.GREEN + "Konfiguration und Claims neu geladen.");
            }
            case "claim", "unclaim", "info" -> {
                if (!(sender instanceof Player player)) {
                    sender.sendMessage(ChunkClaimPlugin.PREFIX + ChatColor.RED + "Dieser Unterbefehl benötigt eine Position im Spiel.");
                    return true;
                }
                Chunk chunk = player.getLocation().getChunk();
                if (args[1].equalsIgnoreCase("claim")) {
                    Player owner = player;
                    if (args.length >= 3) {
                        owner = Bukkit.getPlayerExact(args[2]);
                        if (owner == null) {
                            sender.sendMessage(ChunkClaimPlugin.PREFIX + ChatColor.RED + "Der Besitzer muss online sein.");
                            return true;
                        }
                    }
                    claim(player, chunk, owner, true);
                } else if (args[1].equalsIgnoreCase("unclaim")) {
                    if (!plugin.claims().remove(chunk)) {
                        sender.sendMessage(ChunkClaimPlugin.PREFIX + ChatColor.RED + "Dieser Chunk ist nicht beansprucht.");
                    } else {
                        sender.sendMessage(ChunkClaimPlugin.PREFIX + ChatColor.GREEN + "Chunk administrativ freigegeben.");
                    }
                } else {
                    Claim claim = plugin.claims().get(chunk);
                    sender.sendMessage(ChunkClaimPlugin.PREFIX + (claim == null
                            ? ChatColor.GRAY + "Chunk ist frei."
                            : ChatColor.AQUA + "Besitzer: " + claim.ownerName() + ", vertraute Spieler: " + claim.trusted().size()));
                }
            }
            default -> sender.sendMessage(ChatColor.YELLOW + "Admin: /chunkclaim admin <claim|unclaim|reload|info>");
        }
        return true;
    }

    private void sendHelp(CommandSender sender) {
        sender.sendMessage(ChatColor.AQUA + "" + ChatColor.BOLD + "ChunkClaim — Befehle");
        sender.sendMessage(ChatColor.GRAY + "/chunkclaim " + ChatColor.WHITE + "Menü öffnen");
        sender.sendMessage(ChatColor.GRAY + "/chunkclaim claim " + ChatColor.WHITE + "Chunk beanspruchen");
        sender.sendMessage(ChatColor.GRAY + "/chunkclaim trust|untrust <Spieler> " + ChatColor.WHITE + "Zugriff verwalten");
        sender.sendMessage(ChatColor.GRAY + "/chunkclaim settings|unclaim|list " + ChatColor.WHITE + "Claims verwalten");
        if (sender.hasPermission("chunkclaim.admin")) {
            sender.sendMessage(ChatColor.GRAY + "/chunkclaim admin <claim|unclaim|reload|info>");
        }
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (args.length == 1) {
            return filter(List.of("claim", "trust", "untrust", "unclaim", "settings", "list", "help", "admin"), args[0]);
        }
        if (args.length == 2 && args[0].equalsIgnoreCase("admin") && sender.hasPermission("chunkclaim.admin")) {
            return filter(List.of("claim", "unclaim", "reload", "info"), args[1]);
        }
        if (args.length == 2 && (args[0].equalsIgnoreCase("trust") || args[0].equalsIgnoreCase("untrust"))) {
            return Bukkit.getOnlinePlayers().stream().map(Player::getName).toList();
        }
        if (args.length == 3 && args[0].equalsIgnoreCase("admin") && args[1].equalsIgnoreCase("claim")
                && sender.hasPermission("chunkclaim.admin")) {
            return Bukkit.getOnlinePlayers().stream().map(Player::getName).toList();
        }
        return List.of();
    }

    private List<String> filter(List<String> options, String input) {
        String lower = input.toLowerCase(Locale.ROOT);
        return options.stream().filter(option -> option.startsWith(lower)).toList();
    }
}
