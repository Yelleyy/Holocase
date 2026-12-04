package dev.cipherdev.holocase.session;

import org.bukkit.Location;
import org.bukkit.block.Block;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.io.IOException;
import java.util.*;

/** Blocks that open a case when right-clicked, plus pending "click a block to bind/unbind" requests. */
public final class CrateLocations {
    public record Request(boolean unbind, String caseId, long expiresAtMillis) {}

    private final JavaPlugin plugin;
    private final File file;
    private final Map<String, String> bound = new LinkedHashMap<>(); // "world;x;y;z" -> case id
    private final Map<UUID, Request> requests = new HashMap<>();

    public CrateLocations(JavaPlugin plugin) {
        this.plugin = plugin;
        this.file = new File(plugin.getDataFolder(), "locations.yml");
        YamlConfiguration yml = YamlConfiguration.loadConfiguration(file);
        ConfigurationSection sec = yml.getConfigurationSection("blocks");
        if (sec != null) for (String k : sec.getKeys(false)) bound.put(k.replace('|', ';'), sec.getString(k));
    }

    private static String key(Block b) { return b.getWorld().getName() + ";" + b.getX() + ";" + b.getY() + ";" + b.getZ(); }

    public String caseAt(Block b) { return bound.get(key(b)); }

    public void bind(Block b, String caseId) { bound.put(key(b), caseId); save(); }

    public boolean unbind(Block b) { boolean r = bound.remove(key(b)) != null; if (r) save(); return r; }

    public Map<String, String> all() { return Collections.unmodifiableMap(bound); }

    public void request(UUID player, Request r) { requests.put(player, r); }

    /** Returns and clears a still-valid request. */
    public Request take(UUID player) {
        Request r = requests.remove(player);
        return r != null && r.expiresAtMillis() > System.currentTimeMillis() ? r : null;
    }

    public boolean hasRequest(UUID player) { return requests.containsKey(player); }

    private void save() {
        YamlConfiguration yml = new YamlConfiguration();
        bound.forEach((k, v) -> yml.set("blocks." + k.replace(';', '|'), v));
        try {
            plugin.getDataFolder().mkdirs();
            yml.save(file);
        } catch (IOException e) {
            plugin.getLogger().severe("Could not save locations.yml: " + e.getMessage());
        }
    }
}
