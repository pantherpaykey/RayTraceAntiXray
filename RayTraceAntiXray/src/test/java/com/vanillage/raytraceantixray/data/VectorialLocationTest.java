package com.vanillage.raytraceantixray.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.mockito.Mockito.mock;

import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.util.Vector;
import org.junit.jupiter.api.Test;

class VectorialLocationTest {

    @Test
    void movementPreservesSnapshotsAndAccountsForPoseAndRotation() {
        World world = mock(World.class);
        Location feet = new Location(world, 1, 2, 3, 35, -10);
        VectorialLocation eye = new VectorialLocation(feet.clone().add(0, 1.5, 0));
        assertSame(eye, eye.atEye(feet, 1.5));
        feet.add(1, 0, 0);
        VectorialLocation moved = eye.atEye(feet, 1.5);
        assertEquals(eye.getDirection(), moved.getDirection());
        assertNotSame(eye.getDirection(), moved.getDirection());
        assertEquals(new Vector(1, 3.5, 3), eye.getVector());
        assertEquals(new Vector(2, 3.25, 3), moved.atEye(feet, 1.25).getVector());
        feet.setYaw(75);
        assertEquals(feet.getDirection(), moved.atEye(feet, 1.5).getDirection());
    }

    @Test
    void comparesWorldReferentsPositionAndDirectionByValue() {
        World world = mock(World.class);
        World otherWorld = mock(World.class);
        VectorialLocation location = new VectorialLocation(world, new Vector(1.0, 2.0, 3.0), new Vector(0.0, 1.0, 0.0));

        assertEquals(location, new VectorialLocation(world, new Vector(1.0, 2.0, 3.0), new Vector(0.0, 1.0, 0.0)));
        assertEquals(location.hashCode(), new VectorialLocation(world, new Vector(1.0, 2.0, 3.0), new Vector(0.0, 1.0, 0.0)).hashCode());
        assertNotEquals(location, new VectorialLocation(world, new Vector(1.1, 2.0, 3.0), new Vector(0.0, 1.0, 0.0)));
        assertNotEquals(location, new VectorialLocation(world, new Vector(1.0, 2.0, 3.0), new Vector(1.0, 0.0, 0.0)));
        assertNotEquals(location, new VectorialLocation(otherWorld, new Vector(1.0, 2.0, 3.0), new Vector(0.0, 1.0, 0.0)));
    }
}
