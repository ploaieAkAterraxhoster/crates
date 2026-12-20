package net.terraxx.crates;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import org.bukkit.Bukkit;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;

/** The Terrax+ 3-day rank voucher: gives the rank now and takes it away when the time is up. */
public final class Vouchers implements Listener {
    private final CratesPlugin pl;
    private File file;
    private YamlConfiguration data;

    public Vouchers(CratesPlugin pl) {
        this.pl = pl;
    }

    public void load() {
        file = new File(pl.getDataFolder(), "data.yml");
        data = YamlConfiguration.loadConfiguration(file);
    }

    private void save() {
        try {
            data.save(file);
        } catch (IOException ex) {
            pl.getLogger().warning("Could not save data.yml: " + ex.getMessage());
        }
    }

    public void startTask() {
        Bukkit.getScheduler().runTaskTimer(pl, new Runnable() {
            @Override
            public void run() {
                checkExpired();
            }
        }, 20L * 60, 20L * 60);
    }

    private void run(String path, String player) {
        List<String> cmds = pl.getConfig().getStringList(path);
        for (String c : cmds) {
            Bukkit.dispatchCommand(Bukkit.getConsoleSender(), c.replace("%player%", player));
        }
    }

    @EventHandler
    public void onUse(PlayerInteractEvent e) {
        if (e.getHand() != EquipmentSlot.HAND) {
            return;
        }
        if (e.getAction() != Action.RIGHT_CLICK_AIR && e.getAction() != Action.RIGHT_CLICK_BLOCK) {
            return;
        }
        ItemStack it = e.getItem();
        if (!pl.items.isVoucher(it)) {
            return;
        }
        e.setCancelled(true);
        e.setUseItemInHand(Event.Result.DENY);
        Player p = e.getPlayer();
        ItemStack hand = p.getInventory().getItemInMainHand();
        if (hand.getAmount() > 1) {
            hand.setAmount(hand.getAmount() - 1);
        } else {
            p.getInventory().setItemInMainHand(null);
        }
        redeem(p);
    }

    public void redeem(Player p) {
        int days = pl.getConfig().getInt("voucher.days", 3);
        long now = System.currentTimeMillis();
        String base = "vouchers." + p.getUniqueId();
        long current = data.getLong(base + ".expires", 0L);
        boolean active = current > now;
        long expires = (active ? current : now) + days * 86400000L;
        data.set(base + ".expires", expires);
        data.set(base + ".name", p.getName());
        save();
        if (!active) {
            run("voucher.give-commands", p.getName());
            p.sendMessage(CratesPlugin.color(pl.msg("voucher-redeemed").replace("%days%", String.valueOf(days))));
        } else {
            p.sendMessage(CratesPlugin.color(pl.msg("voucher-extended").replace("%days%", String.valueOf(days))));
        }
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent e) {
        checkExpired();
    }

    /** Only online players are processed, so the rank command always has a real player to act on. */
    public void checkExpired() {
        ConfigurationSection s = data.getConfigurationSection("vouchers");
        if (s == null) {
            return;
        }
        long now = System.currentTimeMillis();
        boolean changed = false;
        int days = pl.getConfig().getInt("voucher.days", 3);
        for (String u : new ArrayList<String>(s.getKeys(false))) {
            if (s.getLong(u + ".expires", 0L) > now) {
                continue;
            }
            Player p;
            try {
                p = Bukkit.getPlayer(UUID.fromString(u));
            } catch (IllegalArgumentException ex) {
                p = null;
            }
            if (p == null) {
                continue;
            }
            run("voucher.expire-commands", p.getName());
            p.sendMessage(CratesPlugin.color(pl.msg("voucher-expired").replace("%days%", String.valueOf(days))));
            data.set("vouchers." + u, null);
            changed = true;
        }
        if (changed) {
            save();
        }
    }
}
