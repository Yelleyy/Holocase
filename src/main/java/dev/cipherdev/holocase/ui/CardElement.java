package dev.cipherdev.holocase.ui;

import dev.cipherdev.holocase.config.CaseDef;
import dev.cipherdev.holocase.config.CaseItem;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.Color;
import org.bukkit.entity.Display;
import org.bukkit.entity.Entity;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.TextDisplay;

import java.util.List;

/** One pooled card slot: rarity glow, frame, dark inner panel, accent bar, 3D item and footer label. */
public final class CardElement {
    public static final double CARD_W = 0.78, CARD_H = 1.10, SPACING = 0.86, ROW_Y = 0.2;
    private static final double BORDER = 0.05, GLOW = 0.06;
    private static final double Z_GLOW = 0.12, Z_FRAME = 0.15, Z_INNER = 0.18, Z_ACCENT = 0.21, Z_ITEM = 0.24, Z_LABEL = 0.27, Z_BADGE = 0.29;
    private static final int INNER_ARGB = 0xFF121220, TRACK_RGB = 0x171726;
    private static final double LABEL_SCALE = 0.42;
    private static final int LABEL_LINE_PX = (int) ((CARD_W - 0.08) / (0.025 * LABEL_SCALE));
    private static final MiniMessage MM = MiniMessage.miniMessage();

    private final TextDisplay glow, frame, inner, accent, label, badge;
    private final ItemDisplay item;
    private CaseItem shown;
    private boolean hiddenNow, lit;

    public CardElement(DisplayBuilder b) {
        glow = b.quad(0, ROW_Y, Z_GLOW, CARD_W + GLOW, CARD_H + GLOW, 0xFF171726);
        frame = b.quad(0, ROW_Y, Z_FRAME, CARD_W, CARD_H, 0xFFFFFFFF);
        inner = b.quad(0, ROW_Y, Z_INNER, CARD_W - 2 * BORDER, CARD_H - 2 * BORDER, INNER_ARGB);
        accent = b.quad(0, ROW_Y, Z_ACCENT, CARD_W - 2 * BORDER, 0.07, 0xFFFFFFFF);
        item = b.item(0, ROW_Y, Z_ITEM, new org.bukkit.inventory.ItemStack(org.bukkit.Material.STONE), 0.5);
        badge = b.text(0, ROW_Y, Z_BADGE, net.kyori.adventure.text.Component.empty(), 0.45, 0, 0xFF000000);
        label = b.text(0, ROW_Y, Z_LABEL, net.kyori.adventure.text.Component.empty(), LABEL_SCALE, LABEL_LINE_PX, 0);
    }

    /** Opaque mix of a base RGB and a colour (overlapping translucent layers draw in random order on the client). */
    public static int blend(int baseRgb, Color c, double t) {
        int r = (int) (((baseRgb >> 16) & 0xFF) * (1 - t) + c.getRed() * t);
        int g = (int) (((baseRgb >> 8) & 0xFF) * (1 - t) + c.getGreen() * t);
        int b = (int) ((baseRgb & 0xFF) * (1 - t) + c.getBlue() * t);
        return (r << 16) | (g << 8) | b;
    }

    public List<Entity> entities() { return List.of(glow, frame, inner, accent, item, label, badge); }

    /**
     * @param jump   teleport instead of interpolating (slot just wrapped around)
     * @param mul    size multiplier (reveal pop); above 1 also brightens the glow
     * @param ticks  interpolation duration
     */
    public void apply(Screen s, CaseDef def, double x, CaseItem card, boolean visible, boolean jump, double mul, int ticks) {
        if (!visible) {
            if (!hiddenNow) {
                for (Entity e : entities()) {
                    Display d = (Display) e;
                    d.setInterpolationDuration(0);
                    d.setTransformation(DisplayBuilder.hidden(s));
                }
                hiddenNow = true;
            }
            shown = null;
            return;
        }
        boolean content = card != shown;
        boolean highlight = mul > 1.0;
        if (content || highlight != lit) {
            Color rc = def.rarity(card.rarity()).color();
            frame.setBackgroundColor(Color.fromARGB(DisplayBuilder.argb(rc, 0xFF)));
            accent.setBackgroundColor(Color.fromARGB(DisplayBuilder.argb(rc, 0xFF)));
            glow.setBackgroundColor(Color.fromARGB(0xFF000000 | blend(TRACK_RGB, rc, highlight ? 0.70 : 0.28)));
            lit = highlight;
        }
        if (content) {
            item.setItemStack(card.icon());
            CaseDef.Rarity rr = def.rarity(card.rarity());
            badge.text(MM.deserialize(" <bold>" + rr.label() + "</bold> "));
            badge.setBackgroundColor(Color.fromARGB(0xFF000000 | blend(0x0A0A12, rr.color(), 0.45)));
            label.text(MM.deserialize(card.footerText()));
            shown = card;
        }
        int dur = (jump || content || hiddenNow) ? 0 : ticks;
        hiddenNow = false;
        for (Entity e : entities()) ((Display) e).setInterpolationDuration(dur);
        double m = mul, w = CARD_W * m, h = CARD_H * m, b = BORDER * m;
        glow.setTransformation(DisplayBuilder.quadTransform(s, x, ROW_Y, Z_GLOW, w + GLOW, h + GLOW));
        frame.setTransformation(DisplayBuilder.quadTransform(s, x, ROW_Y, Z_FRAME, w, h));
        inner.setTransformation(DisplayBuilder.quadTransform(s, x, ROW_Y, Z_INNER, w - 2 * b, h - 2 * b));
        accent.setTransformation(DisplayBuilder.quadTransform(s, x, ROW_Y - h / 2 + b + 0.035 * m, Z_ACCENT, w - 2 * b, 0.07 * m));
        item.setTransformation(DisplayBuilder.itemTransform(s, x, ROW_Y + 0.17 * m, Z_ITEM, 0.58 * m));
        badge.setTransformation(DisplayBuilder.textTransform(s, x, ROW_Y - h / 2 + 0.02 * m, Z_BADGE, 0.45 * m));
        label.setTransformation(DisplayBuilder.textTransform(s, x, ROW_Y - 0.33 * m, Z_LABEL, LABEL_SCALE * m));
    }
}
