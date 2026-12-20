package net.terraxx.crates;

import java.io.File;
import java.util.EnumMap;
import java.util.Map;

import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;

/** Reads the sell prices from DonutCore's shop.yml. */
public final class Prices {
    private final CratesPlugin pl;
    private final Map<Material, Double> sell = new EnumMap<>(Material.class);

    public Prices(CratesPlugin pl) {
        this.pl = pl;
    }

    public void load() {
        sell.clear();
        String path = pl.getConfig().getString("sellaxe.shop-file", "DonutCore/shop.yml");
        File f = new File(pl.getDataFolder().getParentFile(), path);
        if (!f.exists()) {
            pl.getLogger().warning("Shop file not found: " + f.getPath() + " (SellAxe will not sell anything)");
            return;
        }
        YamlConfiguration y = YamlConfiguration.loadConfiguration(f);
        ConfigurationSection cats = y.getConfigurationSection("categories");
        if (cats == null) {
            return;
        }
        for (String cat : cats.getKeys(false)) {
            ConfigurationSection items = cats.getConfigurationSection(cat + ".items");
            if (items == null) {
                continue;
            }
            for (String key : items.getKeys(false)) {
                double price = items.getDouble(key + ".sell", -1);
                Material m = Material.matchMaterial(key);
                if (m == null || price <= 0) {
                    continue;
                }
                Double old = sell.get(m);
                if (old == null || price > old) {
                    sell.put(m, price);
                }
            }
        }
        pl.getLogger().info("Loaded " + sell.size() + " sell prices from " + f.getName());
    }

    public double sell(Material m) {
        Double d = sell.get(m);
        return d == null ? 0 : d;
    }
}
