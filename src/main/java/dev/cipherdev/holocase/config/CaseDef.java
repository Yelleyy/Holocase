package dev.cipherdev.holocase.config;

import org.bukkit.Color;
import org.bukkit.Material;

import java.util.List;
import java.util.Map;
import java.util.Random;

public record CaseDef(String id, String title, String subtitle, Material keyMaterial, int spinTicks,
                      Map<String, Rarity> rarities, List<CaseItem> rewards, Material boxMaterial) {

    public record Rarity(Color color, String label) {}

    public Rarity rarity(String key) {
        Rarity r = rarities.get(key);
        return r != null ? r : new Rarity(Color.WHITE, "<white>" + key);
    }

    public CaseItem roll(Random rnd) {
        double total = 0;
        for (CaseItem i : rewards) total += i.weight();
        double v = rnd.nextDouble() * total;
        for (CaseItem i : rewards) {
            v -= i.weight();
            if (v < 0) return i;
        }
        return rewards.getLast();
    }

    public CaseItem rarest() {
        CaseItem best = rewards.getFirst();
        for (CaseItem i : rewards) if (i.weight() < best.weight()) best = i;
        return best;
    }

    public CaseItem find(String rewardId) {
        for (CaseItem i : rewards) if (i.id().equals(rewardId)) return i;
        return null;
    }
}
