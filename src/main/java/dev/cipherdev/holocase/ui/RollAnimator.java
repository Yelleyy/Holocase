package dev.cipherdev.holocase.ui;

import dev.cipherdev.holocase.session.CrateSession;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitRunnable;

/** Drives the CS2 roll: ease-out quartic scroll, one render per tick, tick sound per card crossed. */
public final class RollAnimator extends BukkitRunnable {
    private final CrateSession session;
    private final double startScroll, endScroll;
    private final int totalTicks;
    private int tick;
    private long lastIndex;

    public RollAnimator(CrateSession session, double startScroll, double endScroll, int totalTicks) {
        this.session = session;
        this.startScroll = startScroll;
        this.endScroll = endScroll;
        this.totalTicks = totalTicks;
        this.lastIndex = Math.round(startScroll / CardElement.SPACING);
    }

    public static double progress(double t) {
        double inv = 1.0 - t;
        return 1.0 - inv * inv * inv * inv;
    }

    @Override
    public void run() {
        Player p = session.player();
        if (!p.isOnline()) { cancel(); return; }
        tick++;
        double t = Math.min(1.0, tick / (double) totalTicks);
        double scroll = startScroll + (endScroll - startScroll) * progress(t);
        session.render(scroll, -1, 1.0, 1);

        long idx = Math.round(scroll / CardElement.SPACING); // card currently under the gold line
        if (idx != lastIndex) {
            lastIndex = idx;
            p.playSound(p.getLocation(), Sound.UI_BUTTON_CLICK, 0.6f, 1.5f);
        }
        if (tick >= totalTicks) {
            cancel();
            session.reveal();
        }
    }
}
