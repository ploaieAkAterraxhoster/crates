package net.terraxx.crates;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

public final class Crate {
    public final String id;
    public final String name;
    public final String title;
    public final String accent;
    public final String color;
    public final List<Reward> rewards = new ArrayList<>();

    public Crate(String id, String name, String title, String accent, String color) {
        this.id = id;
        this.name = name;
        this.title = title;
        this.accent = accent;
        this.color = color;
    }

    public int totalWeight() {
        int total = 0;
        for (Reward r : rewards) {
            total += Math.max(1, r.weight);
        }
        return total;
    }

    public Reward roll() {
        int pick = ThreadLocalRandom.current().nextInt(totalWeight());
        for (Reward r : rewards) {
            pick -= Math.max(1, r.weight);
            if (pick < 0) {
                return r;
            }
        }
        return rewards.get(0);
    }
}
