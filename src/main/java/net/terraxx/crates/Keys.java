package net.terraxx.crates;

import java.io.File;
import java.io.IOException;
import java.util.UUID;

import org.bukkit.configuration.file.YamlConfiguration;

/** Keys are stored per player (keys.yml), they are not items. */
public final class Keys {
    private final CratesPlugin pl;
    private File file;
    private YamlConfiguration data;

    public Keys(CratesPlugin pl) {
        this.pl = pl;
    }

    public void load() {
        file = new File(pl.getDataFolder(), "keys.yml");
        data = YamlConfiguration.loadConfiguration(file);
    }

    private void save() {
        try {
            data.save(file);
        } catch (IOException ex) {
            pl.getLogger().warning("Could not save keys.yml: " + ex.getMessage());
        }
    }

    public int get(UUID player, Crate crate) {
        return data.getInt("keys." + player + "." + crate.id, 0);
    }

    public void add(UUID player, Crate crate, int amount) {
        data.set("keys." + player + "." + crate.id, get(player, crate) + Math.max(0, amount));
        save();
    }

    /** Takes one key. Returns false if the player has none. */
    public boolean take(UUID player, Crate crate) {
        int have = get(player, crate);
        if (have <= 0) {
            return false;
        }
        data.set("keys." + player + "." + crate.id, have - 1 <= 0 ? null : have - 1);
        save();
        return true;
    }

    public void remove(UUID player, Crate crate, int amount) {
        int left = get(player, crate) - Math.max(0, amount);
        data.set("keys." + player + "." + crate.id, left <= 0 ? null : left);
        save();
    }
}
