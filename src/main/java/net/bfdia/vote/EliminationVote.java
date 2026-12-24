package net.bfdia.vote;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.SkullMeta;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.*;

public class EliminationVote extends JavaPlugin implements Listener {

    private final Map<UUID, UUID> votes = new HashMap<>();

    private static class LeaderboardHolder implements InventoryHolder {
        @Override
        public Inventory getInventory() {
            return null;
        }
    }

    @Override
    public void onEnable() {
        Bukkit.getPluginManager().registerEvents(this, this);
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!command.getName().equalsIgnoreCase("vote")) return false;

        if (args.length == 0) {
            sender.sendMessage(Component.text("Use /vote <player> or /vote leaderboard", NamedTextColor.YELLOW));
            return true;
        }

        if (args[0].equalsIgnoreCase("leaderboard")) {
            if (!(sender instanceof Player player)) {
                sender.sendMessage("Only players can open the leaderboard.");
                return true;
            }
            openLeaderboard(player);
            return true;
        }

        if (args[0].equalsIgnoreCase("reset")) {
            if (!sender.hasPermission("vote.reset")) {
                sender.sendMessage(Component.text("You can't reset the votes.", NamedTextColor.RED));
                return true;
            }
            votes.clear();
            sender.sendMessage(Component.text("All votes have been reset.", NamedTextColor.GREEN));
            return true;
        }

        if (!(sender instanceof Player voter)) {
            sender.sendMessage("Only players can vote.");
            return true;
        }

        Player target = Bukkit.getPlayerExact(args[0]);
        if (target == null) {
            voter.sendMessage(Component.text("That player isn't online.", NamedTextColor.RED));
            return true;
        }
        if (target.getUniqueId().equals(voter.getUniqueId())) {
            voter.sendMessage(Component.text("You can't vote for yourself.", NamedTextColor.RED));
            return true;
        }

        votes.put(voter.getUniqueId(), target.getUniqueId());
        voter.sendMessage(Component.text("You voted for " + target.getName() + "!", NamedTextColor.GREEN));
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (args.length != 1) return Collections.emptyList();
        List<String> options = new ArrayList<>();
        options.add("leaderboard");
        if (sender.hasPermission("vote.reset")) options.add("reset");
        for (Player p : Bukkit.getOnlinePlayers()) options.add(p.getName());
        String typed = args[0].toLowerCase();
        options.removeIf(s -> !s.toLowerCase().startsWith(typed));
        return options;
    }

    private void openLeaderboard(Player viewer) {
        Map<UUID, Integer> counts = new HashMap<>();
        for (UUID target : votes.values()) {
            counts.merge(target, 1, Integer::sum);
        }

        List<Map.Entry<UUID, Integer>> sorted = new ArrayList<>(counts.entrySet());
        sorted.sort((a, b) -> b.getValue() - a.getValue());

        Inventory inv = Bukkit.createInventory(new LeaderboardHolder(), 54,
                Component.text("Votes", NamedTextColor.RED, TextDecoration.BOLD));

        int slot = 0;
        int rank = 1;
        for (Map.Entry<UUID, Integer> entry : sorted) {
            if (slot >= 54) break;
            OfflinePlayer op = Bukkit.getOfflinePlayer(entry.getKey());
            String name = op.getName() != null ? op.getName() : "Unknown";

            ItemStack head = new ItemStack(Material.PLAYER_HEAD);
            SkullMeta meta = (SkullMeta) head.getItemMeta();
            meta.setOwningPlayer(op);
            meta.displayName(Component.text("#" + rank + " " + name,
                    rank == 1 ? NamedTextColor.RED : NamedTextColor.YELLOW)
                    .decoration(TextDecoration.ITALIC, false));
            meta.lore(List.of(
                    Component.text("Votes: " + entry.getValue(), NamedTextColor.WHITE)
                            .decoration(TextDecoration.ITALIC, false)));
            head.setItemMeta(meta);

            inv.setItem(slot, head);
            slot++;
            rank++;
        }

        viewer.openInventory(inv);
    }

    @EventHandler
    public void onClick(InventoryClickEvent event) {
        if (event.getInventory().getHolder() instanceof LeaderboardHolder) {
            event.setCancelled(true);
        }
    }
}
