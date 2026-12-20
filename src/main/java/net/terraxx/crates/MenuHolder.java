package net.terraxx.crates;

import java.util.HashMap;
import java.util.Map;

import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;

public final class MenuHolder implements InventoryHolder {
    public enum Type { MAIN, PREVIEW }

    public final Type type;
    public final Crate crate;
    public final Map<Integer, Crate> slots = new HashMap<>();
    public Inventory inv;

    public MenuHolder(Type type, Crate crate) {
        this.type = type;
        this.crate = crate;
    }

    @Override
    public Inventory getInventory() {
        return inv;
    }
}
