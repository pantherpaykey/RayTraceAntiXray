package com.vanillage.raytraceantixray.data;

import java.lang.ref.Reference;
import java.lang.ref.WeakReference;
import java.util.Objects;

import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.util.Vector;

public final class VectorialLocation {
    private final Reference<World> world;
    private final Vector vector;
    private final Vector direction;
    private final float yaw;
    private final float pitch;

    public VectorialLocation(World world, Vector vector, Vector direction) {
        this(new WeakReference<>(world), vector, direction, Float.NaN, Float.NaN);
    }

    private VectorialLocation(Reference<World> world, Vector vector, Vector direction, float yaw, float pitch) {
        this.world = world;
        this.yaw = yaw;
        this.pitch = pitch;
        this.vector = vector;
        this.direction = direction;
    }

    public VectorialLocation(VectorialLocation location) {
        this(location.world, location.vector.clone(), location.direction.clone(), Float.NaN, Float.NaN);
    }

    public VectorialLocation(Location location) {
        this(new WeakReference<>(location.getWorld()), location.toVector(), location.getDirection(), location.getYaw(), location.getPitch());
    }

    /** Updates the first-person eye snapshot without recomputing direction during translation. */
    public VectorialLocation atEye(Location feet, double eyeHeight) {
        double y = feet.getY() + eyeHeight;
        boolean sameWorld = feet.getWorld() == getWorld();
        boolean sameAngles = feet.getYaw() == yaw && feet.getPitch() == pitch;
        if (sameWorld && sameAngles && feet.getX() == vector.getX() && y == vector.getY() && feet.getZ() == vector.getZ()) {
            return this;
        }
        Vector position = new Vector(feet.getX(), y, feet.getZ());
        return new VectorialLocation(sameWorld ? world : new WeakReference<>(feet.getWorld()), position,
            sameAngles ? direction.clone() : feet.getDirection(), feet.getYaw(), feet.getPitch());
    }

    public World getWorld() {
        return world.get();
    }

    public Vector getVector() {
        return vector;
    }

    public Vector getDirection() {
        return direction;
    }

    @Override
    public boolean equals(Object object) {
        if (this == object) {
            return true;
        }
        if (!(object instanceof VectorialLocation that)) {
            return false;
        }
        return Objects.equals(getWorld(), that.getWorld())
            && Objects.equals(vector, that.vector)
            && Objects.equals(direction, that.direction);
    }

    @Override
    public int hashCode() {
        return Objects.hash(getWorld(), vector, direction);
    }
}
