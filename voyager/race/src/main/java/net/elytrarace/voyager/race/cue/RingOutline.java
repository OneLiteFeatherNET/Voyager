package net.elytrarace.voyager.race.cue;

import net.elytrarace.voyager.api.math.Vec3;
import net.elytrarace.voyager.api.race.Ring;
import net.elytrarace.voyager.api.race.RingShape;

import java.util.ArrayList;
import java.util.List;

/**
 * Points on the outline of a ring, in the plane through its centre that its normal defines: a circle, or an ellipse
 * about the ring's major axis. The number of points is the caller's and does not depend on the size of the ring.
 */
public final class RingOutline {

    private RingOutline() {
    }

    /**
     * Returns {@code count} points on the ring's outline, evenly spaced in the parametric angle. The first point is on
     * the major axis of an oval.
     *
     * @param ring the ring to outline
     * @param count how many points to return
     * @return the points, in order round the ring
     */
    public static List<Vec3> points(Ring ring, int count) {
        return switch (ring.shape()) {
            case RingShape.Circle circle -> {
                Vec3 across = anyPerpendicular(ring.normal());
                yield ellipse(ring.center(), across, cross(ring.normal(), across), circle.radius(), circle.radius(),
                        count);
            }
            // The same basis Ring.contains judges an oval in.
            case RingShape.Ellipse oval -> ellipse(ring.center(), oval.majorAxis(),
                    cross(ring.normal(), oval.majorAxis()), oval.radius(), oval.radiusMinor(), count);
        };
    }

    private static List<Vec3> ellipse(Vec3 center, Vec3 major, Vec3 minor, double radius, double radiusMinor,
            int count) {
        List<Vec3> points = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            double angle = 2.0 * Math.PI * i / count;
            points.add(center.plus(major.scale(radius * Math.cos(angle)))
                    .plus(minor.scale(radiusMinor * Math.sin(angle))));
        }
        return List.copyOf(points);
    }

    /** A unit vector perpendicular to the unit vector {@code normal}. */
    private static Vec3 anyPerpendicular(Vec3 normal) {
        // A helper axis that is nearly parallel to the normal would give a cross product near zero.
        Vec3 helper = Math.abs(normal.x()) < 0.9 ? new Vec3(1.0, 0.0, 0.0) : new Vec3(0.0, 1.0, 0.0);
        Vec3 perpendicular = cross(helper, normal);
        return perpendicular.scale(1.0 / perpendicular.length());
    }

    private static Vec3 cross(Vec3 a, Vec3 b) {
        return new Vec3(a.y() * b.z() - a.z() * b.y(), a.z() * b.x() - a.x() * b.z(), a.x() * b.y() - a.y() * b.x());
    }
}
