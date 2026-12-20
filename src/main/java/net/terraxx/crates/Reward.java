package net.terraxx.crates;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import net.kyori.adventure.text.Component;

public final class Reward {
    public int slot;
    public int weight = 1;
    public int amount = 1;
    public String special;
    public String spawner;
    public String material;
    public String name;
    public final List<String> lore = new ArrayList<>();
    public final Map<String, Integer> enchants = new LinkedHashMap<>();

    public static Reward parse(Map<?, ?> m) {
        Reward r = new Reward();
        r.slot = num(m.get("slot"), 0);
        r.weight = num(m.get("weight"), 1);
        r.amount = num(m.get("amount"), 1);
        r.special = str(m.get("special"));
        r.spawner = str(m.get("spawner"));
        r.material = str(m.get("material"));
        r.name = str(m.get("name"));
        Object l = m.get("lore");
        if (l instanceof List) {
            for (Object o : (List<?>) l) {
                r.lore.add(String.valueOf(o));
            }
        }
        Object e = m.get("enchants");
        if (e instanceof Map) {
            for (Map.Entry<?, ?> en : ((Map<?, ?>) e).entrySet()) {
                r.enchants.put(String.valueOf(en.getKey()).toLowerCase(Locale.ROOT), num(en.getValue(), 1));
            }
        }
        return r;
    }

    private static int num(Object o, int def) {
        if (o instanceof Number) {
            return ((Number) o).intValue();
        }
        return def;
    }

    private static String str(Object o) {
        return o == null ? null : String.valueOf(o);
    }

    public ItemStack build(CratesPlugin pl, Crate crate) {
        if (special != null) {
            return pl.items.special(special, crate, amount);
        }
        if (spawner != null) {
            return pl.items.spawner(spawner, amount);
        }
        Material mat = Material.matchMaterial(material == null ? "STONE" : material);
        if (mat == null) {
            mat = Material.BARRIER;
        }
        ItemStack item = new ItemStack(mat, Math.max(1, Math.min(amount, mat.getMaxStackSize())));
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            if (name != null) {
                meta.displayName(CratesPlugin.color(name));
            }
            if (!lore.isEmpty()) {
                List<Component> l = new ArrayList<>();
                for (String s : lore) {
                    l.add(CratesPlugin.color(s));
                }
                meta.lore(l);
            }
            pl.items.applyEnchants(meta, enchants);
            item.setItemMeta(meta);
        }
        return item;
    }
}
