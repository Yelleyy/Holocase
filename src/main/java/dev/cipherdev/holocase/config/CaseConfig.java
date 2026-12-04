package dev.cipherdev.holocase.config;

import org.bukkit.Color;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.util.*;

public final class CaseConfig {
    private final Map<String, CaseDef> cases = new LinkedHashMap<>();

    public static CaseConfig load(JavaPlugin plugin) {
        File file = new File(plugin.getDataFolder(), "cases.yml");
        if (!file.exists()) plugin.saveResource("cases.yml", false);
        YamlConfiguration yml = YamlConfiguration.loadConfiguration(file);
        CaseConfig cfg = new CaseConfig();
        ConfigurationSection root = yml.getConfigurationSection("cases");
        if (root == null) return cfg;
        for (String id : root.getKeys(false)) {
            ConfigurationSection c = root.getConfigurationSection(id);
            if (c == null) continue;
            try {
                CaseDef def = parse(plugin, id, c);
                if (def != null) cfg.cases.put(id, def);
            } catch (Exception ex) {
                plugin.getLogger().warning("Case '" + id + "' skipped: " + ex.getMessage());
            }
        }
        return cfg;
    }

    private static CaseDef parse(JavaPlugin plugin, String id, ConfigurationSection c) {
        Material key = Material.matchMaterial(c.getString("key-item", "TRIPWIRE_HOOK"));
        if (key == null) throw new IllegalArgumentException("invalid key-item");
        Map<String, CaseDef.Rarity> rarities = new LinkedHashMap<>();
        ConfigurationSection rs = c.getConfigurationSection("rarities");
        if (rs != null) for (String rk : rs.getKeys(false)) {
            rarities.put(rk, new CaseDef.Rarity(parseColor(rs.getString(rk + ".color", "#FFFFFF")),
                    rs.getString(rk + ".label", rk)));
        }
        List<CaseItem> rewards = new ArrayList<>();
        ConfigurationSection ws = c.getConfigurationSection("rewards");
        if (ws != null) for (String wk : ws.getKeys(false)) {
            ConfigurationSection w = ws.getConfigurationSection(wk);
            if (w == null) continue;
            Material m = Material.matchMaterial(w.getString("material", ""));
            double weight = w.getDouble("weight", 1.0);
            if (m == null || weight <= 0) {
                plugin.getLogger().warning("Reward '" + id + "/" + wk + "' skipped (bad material or weight)");
                continue;
            }
            Integer cmd = w.contains("custom-model-data") ? w.getInt("custom-model-data") : null;
            rewards.add(new CaseItem(wk, w.getString("rarity", "R"), weight,
                    w.getString("display-name", wk), w.getString("footer-text", wk), m, cmd,
                    List.copyOf(w.getStringList("commands"))));
        }
        if (rewards.isEmpty()) throw new IllegalArgumentException("no valid rewards");
        Material box = Material.matchMaterial(c.getString("box-item", "CHEST"));
        if (box == null || !box.isItem()) {
            plugin.getLogger().warning("Case '" + id + "': invalid box-item, using CHEST");
            box = Material.CHEST;
        }
        return new CaseDef(id, c.getString("title", "CASE"), c.getString("subtitle", ""), key,
                Math.max(40, c.getInt("spin-duration-ticks", 120)), rarities, List.copyOf(rewards), box);
    }

    private static Color parseColor(String hex) {
        String h = hex.startsWith("#") ? hex.substring(1) : hex;
        return Color.fromRGB(Integer.parseInt(h, 16) & 0xFFFFFF);
    }

    public CaseDef get(String id) { return cases.get(id); }
    public Collection<CaseDef> all() { return cases.values(); }
}
