package net.elytrarace.voyager.race.cue;

import net.elytrarace.voyager.api.math.Vec3;
import net.elytrarace.voyager.api.race.Ring;
import net.elytrarace.voyager.api.race.RingShape;
import net.elytrarace.voyager.api.race.RingType;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

class RingOutlineTest {

    private static final double EPSILON = 1e-9;

    /** Below zero on two axes, so that a lost or doubled centre offset cannot hide. */
    private static final Vec3 CENTER = new Vec3(-37.5, 71.0, -88.25);

    @Test
    void aCircleOutlineLiesOnTheRadiusInTheRingsPlane() {
        Vec3 normal = new Vec3(0.0, 0.0, 1.0);

        List<Vec3> points = RingOutline.points(circle(normal, 4.0), 16);

        assertThat(points).hasSize(16).doesNotHaveDuplicates().allSatisfy(point -> {
            assertThat(point.distanceTo(CENTER)).isCloseTo(4.0, within(EPSILON));
            assertThat(point.minus(CENTER).dot(normal)).isCloseTo(0.0, within(EPSILON));
        });
    }

    @Test
    void aTiltedRingsOutlineLiesInItsTiltedPlane() {
        Vec3 normal = new Vec3(0.6, 0.0, 0.8);

        List<Vec3> points = RingOutline.points(circle(normal, 4.0), 16);

        assertThat(points).hasSize(16).allSatisfy(point -> {
            assertThat(point.minus(CENTER).dot(normal)).isCloseTo(0.0, within(EPSILON));
            assertThat(point.distanceTo(CENTER)).isCloseTo(4.0, within(EPSILON));
        });
    }

    /** A normal along the x axis is the case a fixed helper axis gets wrong: the basis collapses to zero. */
    @Test
    void aRingFacingAlongTheXAxisHasAnOutlineToo() {
        Vec3 normal = new Vec3(1.0, 0.0, 0.0);

        List<Vec3> points = RingOutline.points(circle(normal, 3.0), 16);

        assertThat(points).hasSize(16).doesNotHaveDuplicates().allSatisfy(point -> {
            assertThat(point.x()).isCloseTo(CENTER.x(), within(EPSILON));
            assertThat(point.distanceTo(CENTER)).isCloseTo(3.0, within(EPSILON));
        });
    }

    @Test
    void anOvalOutlineSatisfiesItsEllipseAboutItsMajorAxis() {
        Vec3 normal = new Vec3(0.6, 0.0, 0.8);
        Vec3 major = new Vec3(0.0, 1.0, 0.0);
        Vec3 minor = new Vec3(-0.8, 0.0, 0.6);
        Ring ring = new Ring(0, CENTER, normal, new RingShape.Ellipse(6.0, 3.0, major), 10, RingType.BOOST);

        List<Vec3> points = RingOutline.points(ring, 16);

        assertThat(points).hasSize(16).allSatisfy(point -> {
            Vec3 offset = point.minus(CENTER);
            double along = offset.dot(major) / 6.0;
            double across = offset.dot(minor) / 3.0;
            assertThat(along * along + across * across).isCloseTo(1.0, within(EPSILON));
            assertThat(offset.dot(normal)).isCloseTo(0.0, within(EPSILON));
        });
        assertThat(points.stream().mapToDouble(point -> point.distanceTo(CENTER)).max().orElseThrow())
                .isCloseTo(6.0, within(EPSILON));
        assertThat(points.stream().mapToDouble(point -> point.distanceTo(CENTER)).min().orElseThrow())
                .isCloseTo(3.0, within(EPSILON));
        assertThat(points.stream().mapToDouble(point -> Math.abs(point.minus(CENTER).dot(major))).max().orElseThrow())
                .isCloseTo(6.0, within(EPSILON));
    }

    @Test
    void aSmallAndALargeRingHaveTheSameNumberOfPoints() {
        Vec3 normal = new Vec3(0.0, 0.0, 1.0);

        assertThat(RingOutline.points(circle(normal, 0.5), 16)).hasSize(16);
        assertThat(RingOutline.points(circle(normal, 32.0), 16)).hasSize(16);
    }

    private static Ring circle(Vec3 normal, double radius) {
        return new Ring(0, CENTER, normal, radius, 10, RingType.BOOST);
    }
}
