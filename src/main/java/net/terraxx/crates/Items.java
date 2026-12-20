package net.terraxx.crates;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Registry;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;

import net.kyori.adventure.text.Component;

public final class Items {
    private final CratesPlugin pl;
    public final NamespacedKey keyKey;
    public final NamespacedKey toolKey;
    public final NamespacedKey voucherKey;

    public Items(CratesPlugin pl) {
        this.pl = pl;
        this.keyKey = new NamespacedKey(pl, "crate_key");
        this.toolKey = new NamespacedKey(pl, "crate_tool");
        this.voucherKey = new NamespacedKey(pl, "rank_voucher");
    }

    public void applyEnchants(ItemMeta meta, Map<String, Integer> enchants) {
        for (Map.Entry<String, Integer> e : enchants.entrySet()) {
            Enchantment ench = Registry.ENCHANTMENT.get(NamespacedKey.minecraft(e.getKey()));
            if (ench != null) {
                meta.addEnchant(ench, e.getValue(), true);
            } else {
                pl.getLogger().warning("Unknown enchantment: " + e.getKey());
            }
        }
    }

    private static List<Component> lines(String... s) {
        List<Component> l = new ArrayList<>();
        for (String x : s) {
            l.add(CratesPlugin.color(x));
        }
        return l;
    }

    public Material voucherMaterial() {
        Material m = Material.matchMaterial("BLUE_EGG");
        return m != null ? m : Material.EGG;
    }

    /** voucher | pickaxe | shovel | sellaxe */
    public ItemStack special(String kind, Crate crate, int amount) {
        String k = kind.toLowerCase(Locale.ROOT);
        ItemStack item;
        ItemMeta meta;
        if (k.equals("voucher")) {
            int days = pl.getConfig().getInt("voucher.days", 3);
            item = new ItemStack(voucherMaterial(), Math.max(1, amount));
            meta = item.getItemMeta();
            meta.displayName(CratesPlugin.color("&d&lTerrax+ " + days + "-Day Rank Voucher"));
            meta.lore(lines("&7Right-click to receive the", "&dTerrax+ &7rank for &f" + days + " days&7.", "", "&8TerraxSMP voucher"));
            meta.setEnchantmentGlintOverride(true);
            meta.getPersistentDataContainer().set(voucherKey, PersistentDataType.STRING, "terrax_plus");
            item.setItemMeta(meta);
            return item;
        }
        String toolName;
        Material mat;
        String[] desc;
        if (k.equals("pickaxe")) {
            mat = Material.NETHERITE_PICKAXE;
            toolName = crate.name + " Pickaxe";
            desc = new String[] {"&7Mines a &f3x3 &7area at once."};
        } else if (k.equals("shovel")) {
            mat = Material.NETHERITE_SHOVEL;
            toolName = crate.name + " Shovel";
            desc = new String[] {"&7Digs a &f3x3 &7area at once."};
        } else if (k.equals("sellaxe")) {
            mat = Material.NETHERITE_AXE;
            toolName = crate.name + " SellAxe";
            desc = new String[] {"&7Break a &fchest &7with it to", "&7sell everything inside."};
        } else {
            return new ItemStack(Material.BARRIER);
        }
        item = new ItemStack(mat);
        meta = item.getItemMeta();
        meta.displayName(CratesPlugin.color(crate.accent + toolName));
        List<Component> lore = lines(desc);
        lore.add(Component.empty());
        lore.add(CratesPlugin.color("&8" + crate.name + " Crate"));
        meta.lore(lore);
        meta.addEnchant(Enchantment.EFFICIENCY, 6, true);
        meta.addEnchant(Enchantment.UNBREAKING, 3, true);
        meta.addEnchant(Enchantment.MENDING, 1, true);
        if (k.equals("pickaxe") || k.equals("shovel")) {
            meta.addEnchant(Enchantment.FORTUNE, 3, true);
        }
        meta.getPersistentDataContainer().set(toolKey, PersistentDataType.STRING, k);
        item.setItemMeta(meta);
        return item;
    }

    public String toolKind(ItemStack item) {
        if (item == null || !item.hasItemMeta()) {
            return null;
        }
        PersistentDataContainer pdc = item.getItemMeta().getPersistentDataContainer();
        return pdc.get(toolKey, PersistentDataType.STRING);
    }

    public boolean isVoucher(ItemStack item) {
        if (item == null || !item.hasItemMeta()) {
            return false;
        }
        return item.getItemMeta().getPersistentDataContainer().has(voucherKey, PersistentDataType.STRING);
    }

    public ItemStack key(Crate crate, int amount) {
        ItemStack item = new ItemStack(Material.TRIPWIRE_HOOK, Math.max(1, amount));
        ItemMeta meta = item.getItemMeta();
        meta.displayName(CratesPlugin.color(crate.accent + crate.name + " Key"));
        meta.lore(lines("&7Use it in &f/crates &7to open a", crate.title));
        meta.setEnchantmentGlintOverride(true);
        meta.getPersistentDataContainer().set(keyKey, PersistentDataType.STRING, crate.id);
        item.setItemMeta(meta);
        return item;
    }

    private boolean isKeyFor(ItemStack item, Crate crate) {
        if (item == null || !item.hasItemMeta()) {
            return false;
        }
        String id = item.getItemMeta().getPersistentDataContainer().get(keyKey, PersistentDataType.STRING);
        return id != null && id.equals(crate.id);
    }

    public int countKeys(Player p, Crate crate) {
        int n = 0;
        PlayerInventory inv = p.getInventory();
        for (int i = 0; i < inv.getSize(); i++) {
            ItemStack it = inv.getItem(i);
            if (isKeyFor(it, crate)) {
                n += it.getAmount();
            }
        }
        return n;
    }

    public boolean takeKey(Player p, Crate crate) {
        PlayerInventory inv = p.getInventory();
        for (int i = 0; i < inv.getSize(); i++) {
            ItemStack it = inv.getItem(i);
            if (isKeyFor(it, crate)) {
                if (it.getAmount() > 1) {
                    it.setAmount(it.getAmount() - 1);
                } else {
                    inv.setItem(i, null);
                }
                return true;
            }
        }
        return false;
    }

    /** Returns true if everything fit in the inventory. */
    public boolean give(Player p, ItemStack item) {
        Map<Integer, ItemStack> left = p.getInventory().addItem(item);
        for (ItemStack l : left.values()) {
            p.getWorld().dropItemNaturally(p.getLocation(), l);
        }
        return left.isEmpty();
    }
}
