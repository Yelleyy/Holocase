package dev.cipherdev.holocase.listener;

import dev.cipherdev.holocase.HoloCasePlugin;
import dev.cipherdev.holocase.session.CrateSession;
import io.papermc.paper.event.player.PrePlayerAttackEntityEvent;
import dev.cipherdev.holocase.config.CaseDef;
import org.bukkit.Location;
import org.bukkit.block.Block;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.player.*;
import org.bukkit.inventory.EquipmentSlot;

public final class CrateInteractionListener implements Listener {
    private final HoloCasePlugin plugin;

    public CrateInteractionListener(HoloCasePlugin plugin) { this.plugin = plugin; }

    private CrateSession session(Player p) { return plugin.sessions().get(p); }

    @EventHandler(ignoreCancelled = true)
    public void onRightClick(PlayerInteractEntityEvent e) {
        CrateSession s = session(e.getPlayer());
        if (s == null) return;
        e.setCancelled(true);
        if (e.getHand() == EquipmentSlot.HAND) s.click(e.getRightClicked().getUniqueId());
    }

    @EventHandler
    public void onLeftClick(PrePlayerAttackEntityEvent e) {
        CrateSession s = session(e.getPlayer());
        if (s == null) return;
        e.setCancelled(true);
        s.click(e.getAttacked().getUniqueId());
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onUse(PlayerInteractEvent e) {
        Player p = e.getPlayer();
        if (session(p) != null) { e.setCancelled(true); return; }
        Action act = e.getAction();
        if (act != Action.RIGHT_CLICK_BLOCK && act != Action.RIGHT_CLICK_AIR) return;
        EquipmentSlot hand = e.getHand();
        if (hand == null) return;
        Block b = e.getClickedBlock();

        // admin: waiting for a block to bind/unbind
        if (b != null && hand == EquipmentSlot.HAND) {
            var req = plugin.locations().take(p.getUniqueId());
            if (req != null && p.hasPermission("holocase.admin")) {
                e.setCancelled(true);
                if (req.unbind()) {
                    plugin.messages().send(p, plugin.locations().unbind(b) ? "blocks.unbound" : "blocks.not-a-case-block");
                } else {
                    plugin.locations().bind(b, req.caseId());
                    plugin.messages().send(p, "blocks.bound", "block", b.getType().name(), "x", b.getX(), "y", b.getY(), "z", b.getZ(), "case", req.caseId());
                }
                return;
            }
        }

        // box item: right-click (air or block, i.e. "place it") opens and spins at once
        String boxCase = plugin.keys().boxCaseId(e.getItem());
        if (boxCase != null) {
            e.setCancelled(true); // never place the underlying block
            if (!p.hasPermission("holocase.open")) { plugin.messages().send(p, "general.no-permission"); return; }
            CaseDef def = plugin.cases().get(boxCase);
            if (def == null) { plugin.messages().send(p, "blocks.case-missing"); return; }
            plugin.sessions().openWithBox(p, def, hand);
            return;
        }

        // bound block
        if (b == null || hand != EquipmentSlot.HAND) return;
        String caseId = plugin.locations().caseAt(b);
        if (caseId == null) return;
        e.setCancelled(true);
        if (!p.hasPermission("holocase.open")) { plugin.messages().send(p, "general.no-permission"); return; }
        CaseDef def = plugin.cases().get(caseId);
        if (def == null) { plugin.messages().send(p, "blocks.case-missing"); return; }
        plugin.sessions().open(p, def);
    }

    @EventHandler(ignoreCancelled = true)
    public void onBreak(BlockBreakEvent e) {
        if (plugin.locations().caseAt(e.getBlock()) == null) return;
        if (!e.getPlayer().hasPermission("holocase.admin")) { e.setCancelled(true); return; }
        plugin.locations().unbind(e.getBlock());
        plugin.messages().send(e.getPlayer(), "blocks.removed");
    }

    @EventHandler
    public void onDrop(PlayerDropItemEvent e) {
        CrateSession s = session(e.getPlayer());
        if (s != null && s.isLocked()) e.setCancelled(true);
    }

    /** Keeps the player in front of the screen; head rotation stays free. */
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onMove(PlayerMoveEvent e) {
        if (session(e.getPlayer()) == null) return;
        Location from = e.getFrom(), to = e.getTo();
        if (from.getX() != to.getX() || from.getY() != to.getY() || from.getZ() != to.getZ()) {
            Location fixed = from.clone();
            fixed.setYaw(to.getYaw());
            fixed.setPitch(to.getPitch());
            e.setTo(fixed);
        }
    }

    @EventHandler
    public void onDamage(EntityDamageEvent e) {
        if (!(e.getEntity() instanceof Player p)) return;
        CrateSession s = session(p);
        if (s == null) return;
        if (s.isLocked()) { e.setCancelled(true); return; }
        // idle: only a real hit (not zero/creative damage) interrupts the preview
        if (p.getGameMode() == org.bukkit.GameMode.SURVIVAL && e.getFinalDamage() > 0) s.close("damage " + e.getCause());
    }

    @EventHandler
    public void onTeleport(PlayerTeleportEvent e) {
        CrateSession s = session(e.getPlayer());
        if (s == null) return;
        Location to = e.getTo();
        // screen is world-anchored: only a real relocation closes it (grants a rolled prize immediately)
        if (to.getWorld() != s.anchor().getWorld() || to.distanceSquared(s.anchor()) > 36) s.close("teleport " + e.getCause());
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent e) {
        CrateSession s = session(e.getPlayer());
        if (s != null) s.abandon(); // prize stays in pending.yml
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent e) {
        plugin.deliverPending(e.getPlayer());
    }
}
