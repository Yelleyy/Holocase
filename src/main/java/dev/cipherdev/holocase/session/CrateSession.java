package dev.cipherdev.holocase.session;

import dev.cipherdev.holocase.HoloCasePlugin;
import dev.cipherdev.holocase.config.CaseDef;
import dev.cipherdev.holocase.config.CaseItem;
import dev.cipherdev.holocase.ui.*;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.NamespacedKey;
import org.bukkit.Sound;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Interaction;
import org.bukkit.entity.Player;
import org.bukkit.entity.TextDisplay;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.scheduler.BukkitTask;

import java.util.*;
import java.util.concurrent.ThreadLocalRandom;

public final class CrateSession {
    public enum State { IDLE, SPINNING, REVEAL, CLOSED }
    private enum Action { SPIN, RATES, CLOSE }

    public static final int ROW_SIZE = 50, WINNER_INDEX = 42, POOL = 7;
    private static final double WINDOW_W = 4.2, START_SCROLL = 2 * CardElement.SPACING, PANEL_W = 7.0;
    private static final MiniMessage MM = MiniMessage.miniMessage();
    private static final int IDLE_TIMEOUT_TICKS = 20 * 60, REVEAL_TIMEOUT_TICKS = 20 * 10;

    private final HoloCasePlugin plugin;
    private final Player player;
    private final CaseDef def;
    private final Screen screen;
    private final DisplayBuilder builder;
    private final List<Entity> entities = new ArrayList<>();
    private final CardElement[] slots = new CardElement[POOL];
    private final CaseItem[] row = new CaseItem[ROW_SIZE];
    private final Map<UUID, Action> buttons = new HashMap<>();
    private Button spinButton, ratesButton, closeButton;
    private final List<Entity> ratesEntities = new ArrayList<>();
    private boolean ratesOpen;
    private TextDisplay resultText, banner;
    private BukkitTask idleDrift;

    private State state = State.IDLE;
    private CaseItem winner;
    private double landingOffset, scroll = START_SCROLL;
    private RollAnimator animator;
    private BukkitTask timeout;
    private int sparkTick;

    public CrateSession(HoloCasePlugin plugin, Player player, CaseDef def, double distance) {
        this.plugin = plugin;
        this.player = player;
        this.def = def;
        this.screen = new Screen(player.getEyeLocation(), distance);
        this.builder = new DisplayBuilder(plugin, player, screen);
        Random rnd = ThreadLocalRandom.current();
        for (int i = 0; i < ROW_SIZE; i++) row[i] = i < def.rewards().size() ? def.rewards().get(i) : def.roll(rnd);
        buildUi();
        render(scroll, -1, 1.0, 0);
        timeout = Bukkit.getScheduler().runTaskLater(plugin, () -> { if (state == State.IDLE) close("idle timeout"); }, IDLE_TIMEOUT_TICKS);
        // attract mode: the row drifts slowly while the player looks at it
        idleDrift = Bukkit.getScheduler().runTaskTimer(plugin, () -> {
            if (state != State.IDLE || !player.isOnline()) return;
            render(scroll + 0.02, -1, 1.0, 2);
            if (++sparkTick % 4 == 0) { // gold sparkles drifting along the poles (only this player sees them)
                var r = ThreadLocalRandom.current();
                double side = r.nextBoolean() ? -1 : 1;
                player.spawnParticle(org.bukkit.Particle.END_ROD, screen.location(side * (PANEL_W / 2 + 0.05), r.nextDouble(-1.6, 1.9), 0.1),
                        1, 0.02, 0.02, 0.02, 0.005);
            }
        }, 2L, 2L);
    }

    public Player player() { return player; }
    public org.bukkit.Location anchor() { return screen.anchor(); }
    public State state() { return state; }
    public boolean isLocked() { return state == State.SPINNING || state == State.REVEAL; }

    // ---------------------------------------------------------------- UI construction

    private <T extends Entity> T track(T e) { entities.add(e); return e; }

    private static final int GOLD = 0xFFFFD54A, GOLD_DIM = 0xFFB8912A, PANEL_DARK = 0xFF0C0C14, TRACK = 0xFF171726;

    /*
     * The client draws overlapping display entities in arbitrary order, so every layer that sits on top of
     * another one is fully opaque and ~0.03 blocks apart; only the very back panel is translucent.
     */
    private void buildUi() {
        double rowY = CardElement.ROW_Y, bandH = 1.5, edge = WINDOW_W / 2;
        double panelH = 3.7, panelY = 0.15, t = 0.03;
        double left = -PANEL_W / 2, right = PANEL_W / 2, top = panelY + panelH / 2, bottom = panelY - panelH / 2;

        track(builder.quad(0, panelY, 0.00, PANEL_W, panelH, 0xC8000000));

        // closed outline
        track(builder.quad(0, top, 0.03, PANEL_W + t, t, GOLD_DIM));
        track(builder.quad(0, bottom, 0.03, PANEL_W + t, t, GOLD_DIM));
        track(builder.quad(left, panelY, 0.03, t, panelH + t, GOLD_DIM));
        track(builder.quad(right, panelY, 0.03, t, panelH + t, GOLD_DIM));
        for (double cx : new double[]{left, right})
            for (double cy : new double[]{top, bottom})
                track(builder.quad(cx, cy, 0.06, 0.14, 0.14, GOLD));

        // card track: opaque band between the outlines, lighter viewport in the middle
        double bandW = PANEL_W - t;
        track(builder.quad(0, rowY, 0.06, bandW, bandH, PANEL_DARK));
        track(builder.quad(0, rowY, 0.09, WINDOW_W, bandH, TRACK));

        for (int i = 0; i < POOL; i++) {
            slots[i] = new CardElement(builder);
            entities.addAll(slots[i].entities());
        }

        // opaque masks (same colour as the band): cards vanish at the viewport edge
        double maskW = bandW / 2 - edge, maskX = edge + maskW / 2;
        track(builder.quad(-maskX, rowY, 0.32, maskW, bandH, PANEL_DARK));
        track(builder.quad(maskX, rowY, 0.32, maskW, bandH, PANEL_DARK));

        // viewport hairlines span exactly outline to outline; gold pointer
        double bt = rowY + bandH / 2, bb = rowY - bandH / 2;
        track(builder.quad(0, bt, 0.33, bandW, 0.02, GOLD));
        track(builder.quad(0, bb, 0.33, bandW, 0.02, GOLD));
        track(builder.quad(0, rowY, 0.36, 0.03, bandH - 0.1, GOLD));
        track(builder.text(0, bt - 0.06, 0.40, MM.deserialize("<#FFD54A>\u25BC"), 1.3, 0, 0));
        track(builder.text(0, bb + 0.06, 0.40, MM.deserialize("<#FFD54A>\u25B2"), 1.3, 0, 0));


        // titles, result banner (opaque, tinted on reveal), result text, buttons
        track(builder.text(0, 1.52, 0.10, MM.deserialize(def.title()), 2.4, 0, 0));
        track(builder.text(0, 1.14, 0.10, MM.deserialize(def.subtitle()), 1.1, 0, 0));
        banner = track(builder.quad(0, -0.80, 0.06, 4.6, 0.46, 0x00000000));
        resultText = track(builder.text(0, -0.80, 0.12, idleHint(), 1.0, 0, 0));
        spinButton = new Button(builder, screen, -1.1, -1.34, 1.9, 0.52, 1.45, plugin.messages().raw("ui.button-open"), 0xFFFFD54A, 0xFF8A5A10);
        ratesButton = new Button(builder, screen, 0.75, -1.34, 1.2, 0.4, 1.0, plugin.messages().raw("ui.button-rates"), 0xFF6EC8FF, 0xFF14465E);
        closeButton = new Button(builder, screen, 2.05, -1.34, 1.2, 0.4, 1.0, plugin.messages().raw("ui.button-close"), 0xFFFF6B6B, 0xFF7E1F1F);
        entities.addAll(spinButton.entities());
        entities.addAll(ratesButton.entities());
        entities.addAll(closeButton.entities());
        buttons.put(spinButton.hitbox().getUniqueId(), Action.SPIN);
        buttons.put(ratesButton.hitbox().getUniqueId(), Action.RATES);
        buttons.put(closeButton.hitbox().getUniqueId(), Action.CLOSE);
    }

    private Component idleHint() {
        int n = plugin.keys().count(player, def);
        return n > 0 ? plugin.messages().get("ui.hint-with-key", "keys", n) : plugin.messages().get("ui.hint-no-key");
    }

    private void setButton(Button b, boolean visible) {
        for (Entity e : b.entities()) { if (visible) builder.show(e); else builder.hide(e); }
    }

    // ---------------------------------------------------------------- rendering

    /** Positions the pooled cards for the given scroll distance. */
    public void render(double scrollNow, int highlightIndex, double highlightMul, int ticks) {
        this.scroll = scrollNow;
        int lo = (int) Math.floor(scrollNow / CardElement.SPACING + 0.5) - POOL / 2;
        for (int j = 0; j < POOL; j++) {
            int idx = lo + Math.floorMod(j - lo, POOL);
            boolean visible = idx >= 0 && idx < ROW_SIZE;
            double x = idx * CardElement.SPACING - scrollNow;
            double mul = idx == highlightIndex ? highlightMul : 1.0;
            boolean jump = slotIndex[j] != idx;
            slotIndex[j] = idx;
            slots[j].apply(screen, def, x, visible ? row[idx] : null, visible, jump, mul, ticks);
        }
    }
    private final int[] slotIndex = new int[POOL];
    { Arrays.fill(slotIndex, Integer.MIN_VALUE); }

    // ---------------------------------------------------------------- input

    public void click(UUID entityId) {
        Action a = buttons.get(entityId);
        if (a == null) return;
        if (a == Action.SPIN && state == State.IDLE) startSpin(true);
        else if (a == Action.RATES && state == State.IDLE) toggleRates();
        else if (a == Action.CLOSE && (state == State.IDLE || state == State.REVEAL)) close();
    }

    /** Spins immediately; the caller has already taken payment (a box item). */
    public void spinPrepaid() {
        if (state == State.IDLE) startSpin(false);
    }

    private void startSpin(boolean useKey) {
        if (useKey && !plugin.keys().consume(player, def)) {
            plugin.messages().send(player, "open.need-key");
            player.playSound(player.getLocation(), Sound.ENTITY_VILLAGER_NO, 0.8f, 1f);
            return;
        }
        if (timeout != null) timeout.cancel();
        Random rnd = ThreadLocalRandom.current();

        // result is fixed now; persisted so a crash or disconnect cannot lose it
        winner = def.roll(rnd);
        plugin.pending().add(player.getUniqueId(), def.id(), winner.id());
        row[WINNER_INDEX] = winner;

        landingOffset = (rnd.nextDouble() * 2 - 1) * 0.4 * CardElement.CARD_W;
        if (rnd.nextBoolean()) { // near-miss tease: rarest reward right next to where the line stops
            int neighbour = WINNER_INDEX + (landingOffset >= 0 ? 1 : -1);
            row[neighbour] = def.rarest();
        }

        state = State.SPINNING;
        if (idleDrift != null) idleDrift.cancel();
        hideRates();
        setButton(spinButton, false);
        setButton(ratesButton, false);
        setButton(closeButton, false);
        resultText.text(Component.empty());
        double end = WINNER_INDEX * CardElement.SPACING + landingOffset;
        animator = new RollAnimator(this, scroll, end, def.spinTicks());
        animator.runTaskTimer(plugin, 1L, 1L);
    }

    public void reveal() {
        if (state != State.SPINNING) return;
        state = State.REVEAL;
        double end = WINNER_INDEX * CardElement.SPACING + landingOffset;
        render(end, WINNER_INDEX, 1.15, 6);
        CaseDef.Rarity r = def.rarity(winner.rarity());
        resultText.text(plugin.messages().get("ui.reveal", "rarity", r.label(), "name", winner.displayName()));
        resultText.setTransformation(DisplayBuilder.textTransform(screen, 0, -0.80, 0.12, 1.6));
        banner.setInterpolationDuration(6);
        banner.setBackgroundColor(Color.fromARGB(0xFF000000 | CardElement.blend(0x0C0C14, r.color(), 0.38)));
        player.playSound(player.getLocation(), Sound.UI_TOAST_CHALLENGE_COMPLETE, 1f, 1f);
        var burst = screen.location(0, CardElement.ROW_Y, 0.4);
        player.spawnParticle(org.bukkit.Particle.TOTEM_OF_UNDYING, burst, 50, 0.5 * screen.scale(), 0.3 * screen.scale(), 0.05, 0.35);
        player.spawnParticle(org.bukkit.Particle.END_ROD, burst, 25, 0.8 * screen.scale(), 0.4 * screen.scale(), 0.05, 0.08);
        grant();
        closeButton.moveTo(0);
        setButton(closeButton, true);
        timeout = Bukkit.getScheduler().runTaskLater(plugin, () -> close("reveal timeout"), REVEAL_TIMEOUT_TICKS);
    }

    /** Delivers the rolled reward exactly once (pending entry is the guard). */
    private void grant() {
        if (winner != null && plugin.pending().remove(player.getUniqueId(), def.id(), winner.id())) {
            plugin.deliver(player, winner);
        }
    }

    // ---------------------------------------------------------------- drop rates

    private void toggleRates() {
        if (ratesOpen) { hideRates(); return; }
        ratesOpen = true;
        ratesButton.setLabel(plugin.messages().raw("ui.button-back"));
        double rowY = CardElement.ROW_Y, total = 0;
        for (CaseItem i : def.rewards()) total += i.weight();
        List<CaseItem> sorted = new ArrayList<>(def.rewards());
        sorted.sort(Comparator.comparingDouble(CaseItem::weight)); // rarest first

        ratesEntities.add(builder.quad(0, rowY, 0.42, WINDOW_W, 1.45, TRACK | 0xFF000000));
        int n = sorted.size();
        if (n <= 7) {
            ratesEntities.add(builder.textLeft(0, rowY, 0.45, rateLines(sorted, total), 0.8, n));
        } else {
            int half = Math.min(7, (n + 1) / 2);
            List<CaseItem> right = new ArrayList<>(sorted.subList(half, Math.min(n, half + 7)));
            int hidden = n - half - right.size();
            ratesEntities.add(builder.textLeft(-1.02, rowY, 0.45, rateLines(sorted.subList(0, half), total), 0.6, half));
            Component col2 = rateLines(right, total);
            int lines2 = right.size();
            if (hidden > 0) { col2 = col2.append(Component.newline()).append(plugin.messages().get("rates.more", "count", hidden)); lines2++; }
            ratesEntities.add(builder.textLeft(1.02, rowY, 0.45, col2, 0.6, lines2));
        }
        // per-rarity totals in the hint line
        Map<String, Double> byRarity = new LinkedHashMap<>();
        for (String r : def.rarities().keySet()) byRarity.put(r, 0.0);
        for (CaseItem i : def.rewards()) byRarity.merge(i.rarity(), i.weight(), Double::sum);
        StringBuilder sb = new StringBuilder();
        for (var en : byRarity.entrySet()) {
            if (en.getValue() <= 0) continue;
            if (sb.length() > 0) sb.append("   ");
            sb.append(plugin.messages().raw("rates.summary-entry", "rarity", def.rarity(en.getKey()).label(),
                    "percent", String.format(Locale.ROOT, "%.2f%%", en.getValue() / total * 100)));
        }
        resultText.text(MM.deserialize(sb.toString()));
    }

    private Component rateLines(List<CaseItem> items, double total) {
        Component out = Component.empty();
        for (int i = 0; i < items.size(); i++) {
            CaseItem it = items.get(i);
            out = out.append(plugin.messages().get("rates.line", "rarity", def.rarity(it.rarity()).label(),
                    "name", it.displayName(), "percent", String.format(Locale.ROOT, "%.2f%%", it.weight() / total * 100)));
            if (i < items.size() - 1) out = out.append(Component.newline());
        }
        return out;
    }

    private void hideRates() {
        if (!ratesOpen) return;
        ratesOpen = false;
        for (Entity e : ratesEntities) if (e.isValid()) e.remove();
        ratesEntities.clear();
        ratesButton.setLabel(plugin.messages().raw("ui.button-rates"));
        resultText.text(idleHint());
    }

    // ---------------------------------------------------------------- teardown

    /** Closes the session. A predetermined prize is granted now if the player is still online. */
    public void close() { close("manual"); }

    public void close(String reason) {
        if (state == State.CLOSED) return;
        plugin.getLogger().info("Session of " + player.getName() + " closed: " + reason + " (state " + state + ")");
        boolean wasSpinning = state == State.SPINNING;
        state = State.CLOSED;
        if (animator != null && !animator.isCancelled()) animator.cancel();
        if (idleDrift != null) idleDrift.cancel();
        if (timeout != null) timeout.cancel();
        for (Entity e : entities) if (e.isValid()) e.remove();
        entities.clear();
        for (Entity e : ratesEntities) if (e.isValid()) e.remove();
        ratesEntities.clear();
        plugin.sessions().forget(this);
        if (wasSpinning && player.isOnline()) grant();
    }

    /** Disconnect: drop everything, leave the prize in the pending queue for the next join. */
    public void abandon() {
        if (state == State.CLOSED) return;
        state = State.CLOSED;
        if (animator != null && !animator.isCancelled()) animator.cancel();
        if (idleDrift != null) idleDrift.cancel();
        if (timeout != null) timeout.cancel();
        for (Entity e : entities) if (e.isValid()) e.remove();
        entities.clear();
        for (Entity e : ratesEntities) if (e.isValid()) e.remove();
        ratesEntities.clear();
        plugin.sessions().forget(this);
    }
}
