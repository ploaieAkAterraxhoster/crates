package net.terraxx.crates;

import java.util.Locale;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.Tag;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.Container;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.RayTraceResult;

public final class ToolListener implements Listener {
    private final CratesPlugin pl;
    private boolean busy = false;

    public ToolListener(CratesPlugin pl) {
        this.pl = pl;
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onBreak(BlockBreakEvent e) {
        if (busy) {
            return;
        }
        Player p = e.getPlayer();
        ItemStack tool = p.getInventory().getItemInMainHand();
        String kind = pl.items.toolKind(tool);
        if (kind == null) {
            return;
        }
        Block b = e.getBlock();
        if (kind.equals("sellaxe")) {
            sell(e, p, b);
        } else {
            mine3x3(p, tool, b, kind);
        }
    }

    private void mine3x3(Player p, ItemStack tool, Block center, String kind) {
        BlockFace face = BlockFace.UP;
        RayTraceResult r = p.rayTraceBlocks(7);
        if (r != null && r.getHitBlockFace() != null) {
            face = r.getHitBlockFace();
        }
        for (int a = -1; a <= 1; a++) {
            for (int c = -1; c <= 1; c++) {
                if (a == 0 && c == 0) {
                    continue;
                }
                int dx;
                int dy;
                int dz;
                if (face == BlockFace.UP || face == BlockFace.DOWN) {
                    dx = a;
                    dy = 0;
                    dz = c;
                } else if (face == BlockFace.NORTH || face == BlockFace.SOUTH) {
                    dx = a;
                    dy = c;
                    dz = 0;
                } else {
                    dx = 0;
                    dy = a;
                    dz = c;
                }
                Block t = center.getRelative(dx, dy, dz);
                if (!canMine(t, kind)) {
                    continue;
                }
                BlockBreakEvent ev = new BlockBreakEvent(t, p);
                busy = true;
                try {
                    Bukkit.getPluginManager().callEvent(ev);
                } finally {
                    busy = false;
                }
                if (ev.isCancelled()) {
                    continue;
                }
                t.breakNaturally(tool);
            }
        }
    }

    private boolean canMine(Block t, String kind) {
        Material m = t.getType();
        if (m.isAir() || t.isLiquid() || m.getHardness() < 0) {
            return false;
        }
        if (m == Material.SPAWNER || m == Material.TRIAL_SPAWNER || m == Material.VAULT) {
            return false;
        }
        if (t.getState() instanceof Container) {
            return false;
        }
        if (kind.equals("pickaxe")) {
            return Tag.MINEABLE_PICKAXE.isTagged(m);
        }
        return Tag.MINEABLE_SHOVEL.isTagged(m);
    }

    private void sell(BlockBreakEvent e, Player p, Block b) {
        Material m = b.getType();
        if (m != Material.CHEST && m != Material.TRAPPED_CHEST && m != Material.BARREL) {
            return;
        }
        e.setCancelled(true);
        Inventory inv = ((Container) b.getState()).getInventory();
        double total = 0;
        int sold = 0;
        for (int i = 0; i < inv.getSize(); i++) {
            ItemStack it = inv.getItem(i);
            if (it == null || it.getType().isAir() || it.hasItemMeta()) {
                continue;
            }
            double price = pl.prices.sell(it.getType());
            if (price <= 0) {
                continue;
            }
            total += price * it.getAmount();
            sold += it.getAmount();
            inv.setItem(i, null);
        }
        total *= pl.getConfig().getDouble("sellaxe.multiplier", 1.0);
        if (sold <= 0 || total <= 0) {
            p.sendMessage(CratesPlugin.color(pl.msg("sell-nothing")));
            return;
        }
        String money = total == Math.floor(total)
                ? String.valueOf((long) total)
                : String.format(Locale.US, "%.2f", total);
        String cmd = pl.getConfig().getString("sellaxe.pay-command", "eco give %player% %amount%")
                .replace("%player%", p.getName()).replace("%amount%", money);
        Bukkit.dispatchCommand(Bukkit.getConsoleSender(), cmd);
        p.sendMessage(CratesPlugin.color(pl.msg("sell-done")
                .replace("%amount%", String.valueOf(sold)).replace("%money%", money)));
    }
}
