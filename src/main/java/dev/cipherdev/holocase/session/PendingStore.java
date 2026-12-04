package dev.cipherdev.holocase.session;

import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** Rewards that were rolled (and paid for) but not yet delivered. Persisted so a crash cannot eat a prize. */
public final class PendingStore {
    private final JavaPlugin plugin;
    private final File file;
    private final YamlConfiguration yml;

    public PendingStore(JavaPlugin plugin) {
        this.plugin = plugin;
        this.file = new File(plugin.getDataFolder(), "pending.yml");
        this.yml = YamlConfiguration.loadConfiguration(file);
    }

    public synchronized void add(UUID player, String caseId, String rewardId) {
        List<String> list = new ArrayList<>(yml.getStringList(player.toString()));
        list.add(caseId + ":" + rewardId);
        yml.set(player.toString(), list);
        save();
    }

    public synchronized boolean remove(UUID player, String caseId, String rewardId) {
        List<String> list = new ArrayList<>(yml.getStringList(player.toString()));
        boolean removed = list.remove(caseId + ":" + rewardId);
        yml.set(player.toString(), list.isEmpty() ? null : list);
        if (removed) save();
        return removed;
    }

    public synchronized List<String> get(UUID player) {
        return List.copyOf(yml.getStringList(player.toString()));
    }

    private void save() {
        try {
            plugin.getDataFolder().mkdirs();
            yml.save(file);
        } catch (IOException e) {
            plugin.getLogger().severe("Could not save pending.yml: " + e.getMessage());
        }
    }
}
