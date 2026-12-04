package dev.cipherdev.holocase.ui;

import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.Location;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Interaction;
import org.bukkit.entity.TextDisplay;

import java.util.List;

/** Bordered button: outer colour quad, darker inner quad, label and an invisible click hitbox. */
public final class Button {
    public static final double Z = 0.12;
    private final TextDisplay outer, inner, text;
    private final Interaction hit;
    private final Screen screen;
    private final double y, w, h, textScale;

    public Button(DisplayBuilder b, Screen screen, double x, double y, double w, double h, double textScale,
                  String label, int outerArgb, int innerArgb) {
        this.screen = screen;
        this.y = y;
        this.w = w;
        this.h = h;
        this.textScale = textScale;
        outer = b.quad(x, y, Z - 0.06, w, h, outerArgb);
        inner = b.quad(x, y, Z - 0.04, w - 0.07, h - 0.07, innerArgb);
        text = b.text(x, y, Z - 0.02, MiniMessage.miniMessage().deserialize(label), textScale, 0, 0);
        hit = b.hitbox(x, y, Z, (float) (w * 0.9), (float) (h * 1.05));
    }

    public Interaction hitbox() { return hit; }
    public List<Entity> entities() { return List.of(outer, inner, text, hit); }

    public void setLabel(String mm) { text.text(MiniMessage.miniMessage().deserialize(mm)); }

    /** Slides the whole button to a new x (used to centre CLOSE once OPEN is gone). */
    public void moveTo(double x) {
        for (TextDisplay t : List.of(outer, inner, text)) t.setInterpolationDuration(6);
        outer.setTransformation(DisplayBuilder.quadTransform(screen, x, y, Z - 0.06, w, h));
        inner.setTransformation(DisplayBuilder.quadTransform(screen, x, y, Z - 0.04, w - 0.07, h - 0.07));
        text.setTransformation(DisplayBuilder.textTransform(screen, x, y, Z - 0.02, textScale));
        Location loc = screen.location(x, y, Z);
        loc.subtract(0, h * 1.05 / 2 * screen.scale(), 0);
        hit.teleport(loc);
    }
}
