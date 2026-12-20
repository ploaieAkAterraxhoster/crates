package net.terraxx.crates;

import java.util.ArrayList;
import java.util.List;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import net.kyori.adventure.text.Component;

public final class MenuListener implements Listener {
    private final CratesPlugin pl;

    public MenuListener(CratesPlugin pl) {
        this.pl = pl;
    }

    private String prefix() {
        return pl.getConfig().getString("prefix", "");
    }

    public void openMain(Player p) {
        List<Crate> list = new ArrayList<>(pl.crates.values());
        MenuHolder h = new MenuHolder(MenuHolder.Type.MAIN, null);
        Inventory inv = Bukkit.createInventory(h, 27, CratesPlugin.color("&8Crates"));
        h.inv = inv;
        int n = Math.min(list.size(), 9);
        int start = 9 + (9 - n) / 2;
        for (int i = 0; i < n; i++) {
            Crate c = list.get(i);
            Material m = Material.matchMaterial(c.color);
            if (m == null) {
                m = Material.SHULKER_BOX;
            }
            ItemStack it = new ItemStack(m);
            ItemMeta meta = it.getItemMeta();
            meta.displayName(CratesPlugin.color(c.title));
            List<Component> lore = new ArrayList<>();
            lore.add(CratesPlugin.color("&7Your keys: &f" + pl.keys.get(p.getUniqueId(), c)));
            lore.add(Component.empty());
            lore.add(CratesPlugin.color("&aLeft-click &7to choose a reward"));
            lore.add(CratesPlugin.color("&eRight-click &7to preview rewards"));
            meta.lore(lore);
            it.setItemMeta(meta);
            inv.setItem(start + i, it);
            h.slots.put(start + i, c);
        }
        p.openInventory(inv);
    }

    private Inventory rewardsInventory(MenuHolder h, Crate c, String suffix) {
        Inventory inv = Bukkit.createInventory(h, 54, CratesPlugin.color(c.accent + c.name + " Crate &8| &7" + suffix));
        h.inv = inv;
        for (Reward r : c.rewards) {
            if (r.slot < 0 || r.slot >= 54 || r.slot == 49) {
                continue;
            }
            inv.setItem(r.slot, r.build(pl, c));
            h.rewards.put(r.slot, r);
        }
        ItemStack back = new ItemStack(Material.PAPER);
        ItemMeta bm = back.getItemMeta();
        bm.displayName(CratesPlugin.color("&cBack"));
        back.setItemMeta(bm);
        inv.setItem(49, back);
        return inv;
    }

    /** Right-click: just look at the rewards. */
    public void openPreview(Player p, Crate c) {
        MenuHolder h = new MenuHolder(MenuHolder.Type.PREVIEW, c);
        p.openInventory(rewardsInventory(h, c, "Rewards"));
    }

    /** Left-click: the player chooses the reward (costs 1 key). */
    public void openPick(Player p, Crate c) {
        if (pl.keys.get(p.getUniqueId(), c) <= 0) {
            p.closeInventory();
            p.sendMessage(CratesPlugin.color(pl.msg("no-key").replace("%crate%", c.title)));
            p.playSound(p.getLocation(), Sound.ENTITY_VILLAGER_NO, 1f, 1f);
            return;
        }
        MenuHolder h = new MenuHolder(MenuHolder.Type.PICK, c);
        Inventory inv = rewardsInventory(h, c, "Choose your reward");
        for (Integer slot : h.rewards.keySet()) {
            ItemStack it = inv.getItem(slot);
            ItemMeta meta = it.getItemMeta();
            if (meta != null) {
                List<Component> lore = meta.lore() == null ? new ArrayList<Component>() : new ArrayList<Component>(meta.lore());
                lore.add(Component.empty());
                lore.add(CratesPlugin.color("&aClick to claim &7(uses 1 key)"));
                meta.lore(lore);
                it.setItemMeta(meta);
            }
        }
        p.openInventory(inv);
    }

    private void claim(Player p, Crate c, Reward r) {
        if (!pl.keys.take(p.getUniqueId(), c)) {
            p.closeInventory();
            p.sendMessage(CratesPlugin.color(pl.msg("no-key").replace("%crate%", c.title)));
            p.playSound(p.getLocation(), Sound.ENTITY_VILLAGER_NO, 1f, 1f);
            return;
        }
        ItemStack item = r.build(pl, c);
        int amount = item.getAmount();
        boolean fit = pl.items.give(p, item);
        p.closeInventory();
        Component line = CratesPlugin.color(prefix() + "&7You claimed ").append(item.displayName());
        if (amount > 1) {
            line = line.append(CratesPlugin.color(" &7x" + amount));
        }
        line = line.append(CratesPlugin.color(" &7from the " + c.title + "&7."));
        p.sendMessage(line);
        if (!fit) {
            p.sendMessage(CratesPlugin.color(pl.msg("inventory-full")));
        }
        p.playSound(p.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 1f, 1f);
    }

    @EventHandler
    public void onClick(InventoryClickEvent e) {
        if (!(e.getView().getTopInventory().getHolder() instanceof MenuHolder)) {
            return;
        }
        MenuHolder h = (MenuHolder) e.getView().getTopInventory().getHolder();
        e.setCancelled(true);
        if (e.getClickedInventory() == null || e.getClickedInventory() != e.getView().getTopInventory()) {
            return;
        }
        if (!(e.getWhoClicked() instanceof Player)) {
            return;
        }
        Player p = (Player) e.getWhoClicked();
        if (h.type == MenuHolder.Type.MAIN) {
            Crate c = h.slots.get(e.getSlot());
            if (c == null) {
                return;
            }
            if (e.isRightClick()) {
                openPreview(p, c);
            } else {
                openPick(p, c);
            }
        } else if (e.getSlot() == 49) {
            openMain(p);
        } else if (h.type == MenuHolder.Type.PICK) {
            Reward r = h.rewards.get(e.getSlot());
            if (r != null) {
                claim(p, h.crate, r);
            }
        }
    }

    @EventHandler
    public void onDrag(InventoryDragEvent e) {
        if (e.getView().getTopInventory().getHolder() instanceof MenuHolder) {
            e.setCancelled(true);
        }
    }
}
