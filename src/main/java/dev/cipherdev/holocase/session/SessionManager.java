package dev.cipherdev.holocase.session;

import dev.cipherdev.holocase.HoloCasePlugin;
import dev.cipherdev.holocase.config.CaseDef;
import org.bukkit.FluidCollisionMode;
import dev.cipherdev.holocase.ui.Screen;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public final class SessionManager {
    private final HoloCasePlugin plugin;
    private final Map<UUID, CrateSession> sessions = new HashMap<>();

    public SessionManager(HoloCasePlugin plugin) { this.plugin = plugin; }

    public CrateSession get(Player p) { return sessions.get(p.getUniqueId()); }

    /** @return the new session, or null if the player could not open one right now */
    public CrateSession open(Player p, CaseDef def) {
        if (sessions.containsKey(p.getUniqueId())) {
            plugin.messages().send(p, "open.already-open");
            return null;
        }
        if (!p.isOnGround() || p.isInsideVehicle() || p.isFlying()) {
            plugin.messages().send(p, "open.stand-still");
            return null;
        }
        var eye = p.getEyeLocation();
        var flat = new org.bukkit.util.Vector(-Math.sin(Math.toRadians(eye.getYaw())), 0, Math.cos(Math.toRadians(eye.getYaw())));
        var hit = p.getWorld().rayTraceBlocks(eye, flat, Screen.DISTANCE + 0.3, FluidCollisionMode.NEVER, true);
        double dist = hit == null ? Screen.DISTANCE : Math.min(Screen.DISTANCE, hit.getHitPosition().distance(eye.toVector()) - 0.25);
        if (dist < 0.8) {
            plugin.messages().send(p, "open.step-back");
            return null;
        }
        CrateSession session = new CrateSession(plugin, p, def, dist);
        sessions.put(p.getUniqueId(), session);
        return session;
    }

    /** Box item: opens the screen, takes one item from the used hand and starts the spin straight away. */
    public void openWithBox(Player p, CaseDef def, org.bukkit.inventory.EquipmentSlot hand) {
        CrateSession s = open(p, def);
        if (s == null) return; // nothing consumed
        var held = p.getInventory().getItem(hand);
        if (held != null) {
            if (held.getAmount() <= 1) p.getInventory().setItem(hand, null);
            else held.setAmount(held.getAmount() - 1);
        }
        s.spinPrepaid();
    }

    void forget(CrateSession s) { sessions.remove(s.player().getUniqueId(), s); }

    public void closeAll() {
        for (CrateSession s : new ArrayList<>(sessions.values())) s.close();
    }
}
