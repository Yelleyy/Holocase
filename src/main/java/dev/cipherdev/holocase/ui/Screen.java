package dev.cipherdev.holocase.ui;

import org.bukkit.Location;
import org.bukkit.World;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * Local coordinate frame of the floating UI. x = player's right, y = up,
 * z = towards the player (higher z is drawn in front).
 * All display entities sit at {@link #anchor()} with yaw 0; rotation and offsets live in the
 * Transformation, so translations are expressed in world axes.
 */
public final class Screen {
    public static final double DISTANCE = 2.5;

    private final Location anchor;
    private final double k;
    private final double rx, rz, tx, tz;
    private final Quaternionf rotation;

    public Screen(Location eye) { this(eye, DISTANCE); }

    /** @param distance how far in front of the eye the screen floats; everything shrinks proportionally below 2.8 */
    public Screen(Location eye, double distance) {
        this.k = distance / DISTANCE;
        double yaw = Math.toRadians(eye.getYaw());
        double fx = -Math.sin(yaw), fz = Math.cos(yaw);
        this.rx = -Math.cos(yaw);
        this.rz = -Math.sin(yaw);
        this.tx = -fx;
        this.tz = -fz;
        this.anchor = new Location(eye.getWorld(), eye.getX() + fx * distance, eye.getY(), eye.getZ() + fz * distance, 0f, 0f);
        this.rotation = new Quaternionf().rotateY((float) (Math.PI - yaw));
    }

    public double scale() { return k; }

    public Location anchor() { return anchor.clone(); }
    public World world() { return anchor.getWorld(); }
    public Quaternionf rotation() { return new Quaternionf(rotation); }

    /** World-axis offset from the anchor for a local (x, y, z) point. */
    public Vector3f offset(double x, double y, double z) {
        return rawOffset(x * k, y * k, z * k);
    }

    /** Same axes, but in real world blocks (no layout scaling). */
    public Vector3f rawOffset(double x, double y, double z) {
        return new Vector3f((float) (rx * x + tx * z), (float) y, (float) (rz * x + tz * z));
    }

    public Location location(double x, double y, double z) {
        Vector3f o = offset(x, y, z);
        return new Location(anchor.getWorld(), anchor.getX() + o.x, anchor.getY() + o.y, anchor.getZ() + o.z);
    }
}
