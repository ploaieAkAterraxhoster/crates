package net.terraxx.crates;

import java.io.File;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;

public final class CratesPlugin extends JavaPlugin {
    private static final LegacyComponentSerializer LEGACY =
            LegacyComponentSerializer.builder().character('&').hexColors().build();

    public final Map<String, Crate> crates = new LinkedHashMap<>();
    public Items items;
    public Prices prices;
    public Vouchers vouchers;
    public Keys keys;
    public MenuListener menus;

    public static Component color(String s) {
        return LEGACY.deserialize(s).decoration(TextDecoration.ITALIC, false);
    }

    @Override
    public void onEnable() {
        saveDefaultConfig();
        if (!new File(getDataFolder(), "crates.yml").exists()) {
            saveResource("crates.yml", false);
        }
        items = new Items(this);
        prices = new Prices(this);
        vouchers = new Vouchers(this);
        keys = new Keys(this);
        menus = new MenuListener(this);

        loadCrates();
        prices.load();
        vouchers.load();
        keys.load();

        getServer().getPluginManager().registerEvents(menus, this);
        getServer().getPluginManager().registerEvents(new ToolListener(this), this);
        getServer().getPluginManager().registerEvents(vouchers, this);

        CratesCommand cmd = new CratesCommand(this);
        getCommand("crates").setExecutor(cmd);
        getCommand("crates").setTabCompleter(cmd);

        vouchers.startTask();
        getLogger().info("Loaded " + crates.size() + " crates.");
    }

    public void reload() {
        reloadConfig();
        loadCrates();
        prices.load();
    }

    public void loadCrates() {
        crates.clear();
        File f = new File(getDataFolder(), "crates.yml");
        YamlConfiguration y = YamlConfiguration.loadConfiguration(f);
        ConfigurationSection sec = y.getConfigurationSection("crates");
        if (sec == null) {
            getLogger().warning("crates.yml has no 'crates' section.");
            return;
        }
        for (String id : sec.getKeys(false)) {
            ConfigurationSection c = sec.getConfigurationSection(id);
            if (c == null) {
                continue;
            }
            Crate crate = new Crate(
                    id.toLowerCase(Locale.ROOT),
                    c.getString("name", id),
                    c.getString("title", "&f&l" + id + " Crate"),
                    c.getString("accent", "&f&l"),
                    c.getString("color", "WHITE_SHULKER_BOX"));
            for (Map<?, ?> m : c.getMapList("rewards")) {
                crate.rewards.add(Reward.parse(m));
            }
            crates.put(crate.id, crate);
        }
    }

    public String msg(String key) {
        return getConfig().getString("prefix", "") + getConfig().getString("messages." + key, key);
    }

    public Crate crate(String id) {
        return id == null ? null : crates.get(id.toLowerCase(Locale.ROOT));
    }
}
