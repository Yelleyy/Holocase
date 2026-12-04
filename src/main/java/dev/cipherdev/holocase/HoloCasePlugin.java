package dev.cipherdev.holocase;

import dev.cipherdev.holocase.config.CaseConfig;
import dev.cipherdev.holocase.config.CaseDef;
import dev.cipherdev.holocase.config.CaseItem;
import dev.cipherdev.holocase.listener.CrateInteractionListener;
import dev.cipherdev.holocase.session.KeyManager;
import dev.cipherdev.holocase.session.PendingStore;
import dev.cipherdev.holocase.session.SessionManager;
import dev.cipherdev.holocase.ui.DisplayBuilder;
import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

public final class HoloCasePlugin extends JavaPlugin {
    private CaseConfig cases;
    private SessionManager sessions;
    private PendingStore pending;
    private KeyManager keys;
    private Messages messages;
    private dev.cipherdev.holocase.session.CrateLocations locations;

    @Override
    public void onEnable() {
        messages = new Messages(this);
        cases = CaseConfig.load(this);
        pending = new PendingStore(this);
        keys = new KeyManager(this);
        locations = new dev.cipherdev.holocase.session.CrateLocations(this);
        sessions = new SessionManager(this);
        getServer().getPluginManager().registerEvents(new CrateInteractionListener(this), this);
        var cmd = new CrateCommand(this);
        getCommand("holocase").setExecutor(cmd);
        getCommand("holocase").setTabCompleter(cmd);
        sweepStrayDisplays();
        for (Player p : Bukkit.getOnlinePlayers()) deliverPending(p);
        getLogger().info("Loaded " + cases.all().size() + " case(s).");
    }

    @Override
    public void onDisable() {
        if (sessions != null) sessions.closeAll(); // removes every display; grants rolled prizes
    }

    public void reloadCases() {
        sessions.closeAll();
        messages.reload();
        cases = CaseConfig.load(this);
    }

    /** Removes leftovers from a previous crash (entities are non-persistent, so this is only a safety net). */
    private void sweepStrayDisplays() {
        for (World w : Bukkit.getWorlds())
            for (Entity e : w.getEntities())
                if (e.getScoreboardTags().contains(DisplayBuilder.TAG)) e.remove();
    }

    public void deliver(Player p, CaseItem item) {
        for (String c : item.commands())
            Bukkit.dispatchCommand(Bukkit.getConsoleSender(), c.replace("%player%", p.getName()));
    }

    public void deliverPending(Player p) {
        Bukkit.getScheduler().runTaskLater(this, () -> {
            if (!p.isOnline()) return;
            for (String entry : pending.get(p.getUniqueId())) {
                String[] parts = entry.split(":", 2);
                CaseDef def = cases.get(parts[0]);
                CaseItem item = def == null ? null : def.find(parts[1]);
                if (item != null && pending.remove(p.getUniqueId(), parts[0], parts[1])) {
                    deliver(p, item);
                    messages.send(p, "delivery.pending-delivered", "reward", item.displayName());
                }
            }
        }, 40L);
    }

    public CaseConfig cases() { return cases; }
    public SessionManager sessions() { return sessions; }
    public PendingStore pending() { return pending; }
    public Messages messages() { return messages; }
    public KeyManager keys() { return keys; }
    public dev.cipherdev.holocase.session.CrateLocations locations() { return locations; }
}
