package dev.cipherdev.holocase.ui;

import net.kyori.adventure.text.Component;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.entity.Display;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Interaction;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Player;
import org.bukkit.entity.TextDisplay;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;
import org.bukkit.util.Transformation;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.function.Consumer;

/**
 * Spawns per-player display entities. Geometry constants come from the vanilla client's
 * TextDisplay renderer: a one-line " " text draws a background quad of 0.1 x 0.25 blocks at scale 1 (4 px wide, measured in game),
 * its bottom edge on the entity origin and its centre 0.0125 blocks to the right.
 */
public final class DisplayBuilder {
    public static final String TAG = "holocase";
    private static final float QUAD_W = 0.1f, QUAD_H = 0.25f, QUAD_CX = 0.0125f, QUAD_CY = 0.125f;
    private static final float TEXT_CY = 0.125f; // vertical centre of a single text line at scale 1
    private static final Display.Brightness FULLBRIGHT = new Display.Brightness(15, 15);

    private final Plugin plugin;
    private final Player viewer;
    private final Screen screen;

    public DisplayBuilder(Plugin plugin, Player viewer, Screen screen) {
        this.plugin = plugin;
        this.viewer = viewer;
        this.screen = screen;
    }

    public static int argb(Color c, int alpha) {
        return (alpha << 24) | (c.getRed() << 16) | (c.getGreen() << 8) | c.getBlue();
    }

    public static Transformation quadTransform(Screen s, double cx, double cy, double z, double w, double h) {
        float k = (float) s.scale();
        float sx = (float) (w / QUAD_W) * k, sy = (float) (h / QUAD_H) * k;
        Vector3f t = s.offset(cx, cy, z);
        Vector3f shift = s.rawOffset(QUAD_CX * sx, QUAD_CY * sy, 0);
        t.sub(shift);
        return new Transformation(t, s.rotation(), new Vector3f(sx, sy, 0.001f), new Quaternionf());
    }

    public static Transformation textTransform(Screen s, double cx, double cy, double z, double scale) {
        return textTransform(s, cx, cy, z, scale, 1);
    }

    /** Multi-line block: text grows upwards from the origin, so centre it on the line count. */
    public static Transformation textTransform(Screen s, double cx, double cy, double z, double scale, int lines) {
        float ss = (float) (scale * s.scale());
        Vector3f t = s.offset(cx, cy, z);
        t.sub(0, TEXT_CY * lines * ss, 0);
        return new Transformation(t, s.rotation(), new Vector3f(ss), new Quaternionf());
    }

    public static Transformation itemTransform(Screen s, double cx, double cy, double z, double size) {
        float sz = (float) (size * s.scale());
        return new Transformation(s.offset(cx, cy, z), s.rotation(), new Vector3f(sz, sz, sz * 0.02f), new Quaternionf());
    }

    public static Transformation hidden(Screen s) {
        return new Transformation(s.offset(0, 0, 0), s.rotation(), new Vector3f(0f), new Quaternionf());
    }

    private <T extends Display> T spawn(Class<T> type, Location loc, Consumer<T> init) {
        T e = loc.getWorld().spawn(loc, type, d -> {
            d.setVisibleByDefault(false);
            d.setPersistent(false);
            d.addScoreboardTag(TAG);
            d.setBrightness(FULLBRIGHT);
            d.setInterpolationDelay(0);
            d.setInterpolationDuration(1);
            d.setTeleportDuration(0);
            init.accept(d);
        });
        viewer.showEntity(plugin, e);
        return e;
    }

    public TextDisplay quad(double cx, double cy, double z, double w, double h, int argb) {
        return spawn(TextDisplay.class, screen.anchor(), d -> {
            d.text(Component.text(" "));
            d.setDefaultBackground(false);
            d.setBackgroundColor(Color.fromARGB(argb));
            d.setTransformation(quadTransform(screen, cx, cy, z, w, h));
        });
    }

    public TextDisplay text(double cx, double cy, double z, Component text, double scale, int lineWidthPx, int bgArgb) {
        return spawn(TextDisplay.class, screen.anchor(), d -> {
            d.text(text);
            d.setDefaultBackground(false);
            d.setBackgroundColor(Color.fromARGB(bgArgb));
            d.setShadowed(true);
            if (lineWidthPx > 0) d.setLineWidth(lineWidthPx);
            d.setTransformation(textTransform(screen, cx, cy, z, scale));
        });
    }

    /** Left-aligned multi-line text block (used by the rates table). */
    public TextDisplay textLeft(double cx, double cy, double z, Component text, double scale, int lines) {
        return spawn(TextDisplay.class, screen.anchor(), d -> {
            d.text(text);
            d.setDefaultBackground(false);
            d.setBackgroundColor(Color.fromARGB(0));
            d.setShadowed(true);
            d.setAlignment(TextDisplay.TextAlignment.LEFT);
            d.setTransformation(textTransform(screen, cx, cy, z, scale, lines));
        });
    }

    public ItemDisplay item(double cx, double cy, double z, ItemStack stack, double size) {
        return spawn(ItemDisplay.class, screen.anchor(), d -> {
            d.setItemStack(stack);
            d.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.GUI);
            d.setTransformation(itemTransform(screen, cx, cy, z, size));
        });
    }

    /** Clickable hitbox; position is the centre of the box in screen coordinates. */
    public Interaction hitbox(double cx, double cy, double z, float width, float height) {
        final float w = width * (float) screen.scale(), h = height * (float) screen.scale();
        Location loc = screen.location(cx, cy, z);
        loc.subtract(0, h / 2.0, 0);
        Interaction e = loc.getWorld().spawn(loc, Interaction.class, i -> {
            i.setVisibleByDefault(false);
            i.setPersistent(false);
            i.addScoreboardTag(TAG);
            i.setInteractionWidth(w);
            i.setInteractionHeight(h);
            i.setResponsive(true);
        });
        viewer.showEntity(plugin, e);
        return e;
    }

    public void show(Entity e) { viewer.showEntity(plugin, e); }
    public void hide(Entity e) { viewer.hideEntity(plugin, e); }
}
