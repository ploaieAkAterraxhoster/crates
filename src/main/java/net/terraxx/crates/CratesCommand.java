package net.terraxx.crates;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

public final class CratesCommand implements CommandExecutor, TabCompleter {
    private final CratesPlugin pl;

    public CratesCommand(CratesPlugin pl) {
        this.pl = pl;
    }

    @Override
    public boolean onCommand(CommandSender s, Command cmd, String label, String[] a) {
        if (a.length == 0) {
            if (!(s instanceof Player)) {
                s.sendMessage("Only players can open the crates menu.");
                return true;
            }
            pl.menus.openMain((Player) s);
            return true;
        }
        String sub = a[0].toLowerCase(Locale.ROOT);
        if (sub.equals("keys")) {
            OfflinePlayer t;
            if (a.length >= 2 && s.hasPermission("crates.admin")) {
                t = Bukkit.getOfflinePlayer(a[1]);
            } else if (s instanceof Player) {
                t = (Player) s;
            } else {
                s.sendMessage("Usage: /crates keys <player>");
                return true;
            }
            StringBuilder sb = new StringBuilder();
            for (Crate c : pl.crates.values()) {
                if (sb.length() > 0) {
                    sb.append("&8, ");
                }
                sb.append(c.title).append("&7: &f").append(pl.keys.get(t.getUniqueId(), c));
            }
            s.sendMessage(CratesPlugin.color(pl.getConfig().getString("prefix", "") + "&7Keys: " + sb));
            return true;
        }
        if (!s.hasPermission("crates.admin")) {
            s.sendMessage(CratesPlugin.color("&cYou don't have permission."));
            return true;
        }
        if (sub.equals("reload")) {
            pl.reload();
            s.sendMessage(CratesPlugin.color("&aCrates reloaded (" + pl.crates.size() + " crates)."));
            return true;
        }
        if (sub.equals("givekey")) {
            // /crates giveKey <player> <crate> [amount]
            if (a.length < 3) {
                s.sendMessage(CratesPlugin.color("&cUsage: /crates giveKey <player> <crate> [amount]"));
                return true;
            }
            OfflinePlayer t = Bukkit.getOfflinePlayer(a[1]);
            Crate c = pl.crate(a[2]);
            if (c == null || (!t.isOnline() && !t.hasPlayedBefore())) {
                s.sendMessage(CratesPlugin.color("&cPlayer or crate not found."));
                return true;
            }
            int amount = 1;
            if (a.length >= 4) {
                try {
                    amount = Math.max(1, Integer.parseInt(a[3]));
                } catch (NumberFormatException ex) {
                    amount = 1;
                }
            }
            pl.keys.add(t.getUniqueId(), c, amount);
            Player online = t.getPlayer();
            if (online != null) {
                online.sendMessage(CratesPlugin.color(pl.msg("key-received")
                        .replace("%amount%", String.valueOf(amount))
                        .replace("%crate%", c.title)
                        .replace("%keys%", amount == 1 ? "Key" : "Keys")));
            }
            s.sendMessage(CratesPlugin.color("&aGave " + amount + " " + c.name + " key(s) to " + a[1] + "."));
            return true;
        }
        if (sub.equals("takekey")) {
            // /crates takeKey <player> <crate> [amount]
            if (a.length < 3) {
                s.sendMessage(CratesPlugin.color("&cUsage: /crates takeKey <player> <crate> [amount]"));
                return true;
            }
            OfflinePlayer t = Bukkit.getOfflinePlayer(a[1]);
            Crate c = pl.crate(a[2]);
            if (c == null) {
                s.sendMessage(CratesPlugin.color("&cCrate not found."));
                return true;
            }
            int amount = 1;
            if (a.length >= 4) {
                try {
                    amount = Math.max(1, Integer.parseInt(a[3]));
                } catch (NumberFormatException ex) {
                    amount = 1;
                }
            }
            pl.keys.remove(t.getUniqueId(), c, amount);
            s.sendMessage(CratesPlugin.color("&aRemoved " + amount + " " + c.name + " key(s) from " + a[1] + "."));
            return true;
        }
        if (sub.equals("giveitem")) {
            // /crates giveItem <player> <voucher|pickaxe|shovel|sellaxe> [crate]
            if (a.length < 3) {
                s.sendMessage(CratesPlugin.color("&cUsage: /crates giveItem <player> <voucher|pickaxe|shovel|sellaxe> [crate]"));
                return true;
            }
            Player t = Bukkit.getPlayerExact(a[1]);
            if (t == null) {
                s.sendMessage(CratesPlugin.color("&cPlayer not found."));
                return true;
            }
            String kind = a[2].toLowerCase(Locale.ROOT);
            Crate c = a.length >= 4 ? pl.crate(a[3]) : pl.crate("glacier");
            if (c == null) {
                c = pl.crates.values().isEmpty() ? null : pl.crates.values().iterator().next();
            }
            if (c == null) {
                s.sendMessage(CratesPlugin.color("&cNo crates loaded."));
                return true;
            }
            ItemStack item = pl.items.special(kind, c, 1);
            pl.items.give(t, item);
            s.sendMessage(CratesPlugin.color("&aGave a " + kind + " to " + t.getName() + "."));
            return true;
        }
        s.sendMessage(CratesPlugin.color("&cUsage: /crates [giveKey|giveItem|reload]"));
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender s, Command cmd, String label, String[] a) {
        List<String> out = new ArrayList<>();
        if (!s.hasPermission("crates.admin")) {
            return out;
        }
        if (a.length == 1) {
            out.addAll(Arrays.asList("keys", "giveKey", "takeKey", "giveItem", "reload"));
        } else if (a.length == 2) {
            for (Player p : Bukkit.getOnlinePlayers()) {
                out.add(p.getName());
            }
        } else if (a.length == 3 && (a[0].equalsIgnoreCase("giveKey") || a[0].equalsIgnoreCase("takeKey"))) {
            out.addAll(pl.crates.keySet());
        } else if (a.length == 3 && a[0].equalsIgnoreCase("giveItem")) {
            out.addAll(Arrays.asList("voucher", "pickaxe", "shovel", "sellaxe"));
        } else if (a.length == 4 && a[0].equalsIgnoreCase("giveItem")) {
            out.addAll(pl.crates.keySet());
        }
        String last = a[a.length - 1].toLowerCase(Locale.ROOT);
        List<String> filtered = new ArrayList<>();
        for (String o : out) {
            if (o.toLowerCase(Locale.ROOT).startsWith(last)) {
                filtered.add(o);
            }
        }
        return filtered;
    }
}
