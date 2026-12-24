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

    // voter UUID -> the player they voted for
    private final Map<UUID, UUID> votes = new HashMap<>();

    // Marker so we know a click is inside our menu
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

        // /vote leaderboard
        if (args[0].equalsIgnoreCase("leaderboard")) {
            if (!(sender instanceof Player player)) {
                sender.sendMessage("Only players can open the leaderboard.");
                return true;
            }
            openLeaderboard(player);
            return true;
        }

        // /vote reset
        if (args[0].equalsIgnoreCase("reset")) {
            if (!sender.hasPermission("vote.reset")) {
                sender.sendMessage(Component.text("You can't reset the votes.", NamedTextColor.RED));
                return true;
            }
            votes.clear();
            sender.sendMessage(Component.text("All votes have been reset.", NamedTextColor.GREEN));
            return true;
        }

        // /vote <player>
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

        // One vote each. Voting again just changes your vote.
        votes.put(voter.getUniqueId(), target.getUniqueId());
        voter.sendMessage(Component.text("You voted for " + target.getName() + "!", NamedTextColor.GREEN));
