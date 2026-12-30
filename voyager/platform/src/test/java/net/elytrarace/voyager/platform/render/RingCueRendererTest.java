package net.elytrarace.voyager.platform.render;

import net.elytrarace.voyager.api.math.Vec3;
import net.elytrarace.voyager.api.race.BoostConfig;
import net.elytrarace.voyager.api.race.GuideLine;
import net.elytrarace.voyager.api.race.MapDefinition;
import net.elytrarace.voyager.api.race.Ring;
import net.elytrarace.voyager.api.race.RingType;
import net.elytrarace.voyager.race.cue.RingOutline;
import net.minestom.server.particle.Particle;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/** Which rings and which points a racer is shown, decided with no server. */
class RingCueRendererTest {

    /** Ring 1 BOOST, ring 2 STANDARD, ring 3 SLOW, ring 4 CHECKPOINT, ring 5 BOOST, twenty blocks apart. */
    private static final MapDefinition COURSE = course(
            RingType.CHECKPOINT, RingType.BOOST, RingType.STANDARD, RingType.SLOW, RingType.CHECKPOINT, RingType.BOOST);

    private static final Vec3 NEAR_START = new Vec3(0.0, 64.0, 0.0);

    private final RingCueRenderer renderer = new RingCueRenderer(RingOutline::points);

    @Test
    void drawsEveryUpcomingCuedRingAndNoStandardRing() {
        assertThat(ringsShown(0, NEAR_START)).containsExactly(0, 1, 3, 4, 5);
    }

    @Test
    void hidesPassedRings() {
        assertThat(ringsShown(3, NEAR_START)).containsExactly(3, 4, 5);
    }

    /** The racer is beyond ring 3 but has not passed it: the cue follows the counter, not the position. */
    @Test
    void keepsAMissedRingUntilItIsPassed() {
        Vec3 beyondRingThree = new Vec3(0.0, 64.0, 75.0);

        assertThat(ringsShown(3, beyondRingThree)).contains(3);
        assertThat(ringsShown(4, beyondRingThree)).doesNotContain(3);
    }

    @Test
    void redrawsTheRingsInFrontAfterAResetLowersThePassedCount() {
        assertThat(ringsShown(6, NEAR_START)).isEmpty();
        assertThat(ringsShown(4, NEAR_START)).containsExactly(4, 5);
    }

    @Test
    void drawsNothingForAFinishedRun() {
        assertThat(renderer.cuePoints(COURSE, COURSE.rings().size(), NEAR_START)).isEmpty();
    }

    @Test
    void sendsSixteenPointsForEachRingWhollyInReach() {
        assertThat(renderer.cuePoints(COURSE, 5, NEAR_START)).hasSize(16);
    }

    @Test
    void dropsPointsBeyondTheReachAndKeepsOneExactlyAtIt() {
        MapDefinition one = course(RingType.BOOST);
        Vec3 point = renderer.cuePoints(one, 0, NEAR_START).getFirst().at();
        Vec3 exactly = point.plus(new Vec3(0.0, 0.0, -120.0));
        Vec3 past = point.plus(new Vec3(0.0, 0.0, -120.001));

        assertThat(renderer.cuePoints(one, 0, exactly)).extracting(RingCueRenderer.CuePoint::at).contains(point);
        assertThat(renderer.cuePoints(one, 0, past)).extracting(RingCueRenderer.CuePoint::at)
                .doesNotContain(point);
    }

    /** The ring is 5 wide and stands 119.95 blocks ahead: its nearer rim is within reach and its far rim is not. */
    @Test
    void sendsOnlyThePointsOfARingThatIsPartlyInReach() {
        MapDefinition one = course(RingType.BOOST);
        Vec3 racerAt = new Vec3(5.0, 64.0, -119.95);

        List<RingCueRenderer.CuePoint> sent = renderer.cuePoints(one, 0, racerAt);

        assertThat(sent).isNotEmpty().hasSizeLessThan(16)
                .allSatisfy(cue -> assertThat(cue.at().distanceTo(racerAt)).isLessThanOrEqualTo(120.0));
    }

    @Test
    void sendsNothingForARingWhollyBeyondTheReach() {
        assertThat(renderer.cuePoints(course(RingType.BOOST), 0, new Vec3(0.0, 64.0, -140.0))).isEmpty();
    }

    @Test
    void eachCuedTypeHasItsOwnLookAndStandardHasNone() {
        assertThat(RingCueStyle.of(RingType.BOOST)).map(RingCueStyle::particle).contains(Particle.FLAME);
        assertThat(RingCueStyle.of(RingType.SLOW)).map(RingCueStyle::particle).contains(Particle.SNOWFLAKE);
        // Not COMPOSTER: the same green glint, but vanilla gives it a life of 3 to 7 ticks. See RingCueStyle.
        assertThat(RingCueStyle.of(RingType.CHECKPOINT)).map(RingCueStyle::particle)
                .contains(Particle.HAPPY_VILLAGER);
        assertThat(RingCueStyle.of(RingType.STANDARD)).isEmpty();
    }

    @Test
    void eachPointCarriesTheLookOfItsRing() {
        assertThat(renderer.cuePoints(COURSE, 3, NEAR_START))
                .extracting(RingCueRenderer.CuePoint::ringIndex, RingCueRenderer.CuePoint::particle)
                .contains(org.assertj.core.groups.Tuple.tuple(3, Particle.SNOWFLAKE),
                        org.assertj.core.groups.Tuple.tuple(4, Particle.HAPPY_VILLAGER),
                        org.assertj.core.groups.Tuple.tuple(5, Particle.FLAME));
    }

    @Test
    void theRefreshShowsNoGapForAnyLook() {
        assertThat(List.of(RingType.BOOST, RingType.SLOW, RingType.CHECKPOINT)).allSatisfy(type ->
                assertThat(RingCueRenderer.REFRESH_TICKS * 2)
                        .as("twice the refresh against the shortest life of the %s look", type)
                        .isLessThanOrEqualTo(RingCueStyle.of(type).orElseThrow().shortestLifeTicks()));
    }

    /** 16 points every 6 ticks is 320/6, which the spec rounds to 53.3 packets a second. */
    @Test
    void oneRingCostsARacerAtMostTheCostRule() {
        assertThat(RingCueRenderer.POINTS_PER_RING * 20.0 / RingCueRenderer.REFRESH_TICKS)
                .isLessThanOrEqualTo(320.0 / 6);
    }

    /** The cache holds one map: going back to an earlier map computes its outlines again. */
    @Test
    void keepsTheOutlinesOfTheCurrentMapOnly() {
        List<Ring> computed = new java.util.ArrayList<>();
        RingCueRenderer counting = new RingCueRenderer((ring, count) -> {
            computed.add(ring);
            return RingOutline.points(ring, count);
        });
        MapDefinition first = course(RingType.BOOST);
        MapDefinition second = course(RingType.SLOW);

        counting.cuePoints(first, 0, NEAR_START);
        counting.cuePoints(first, 0, NEAR_START);
        counting.cuePoints(second, 0, NEAR_START);
        counting.cuePoints(first, 0, NEAR_START);

        assertThat(computed).extracting(Ring::type)
                .containsExactly(RingType.BOOST, RingType.SLOW, RingType.BOOST);
    }

    private List<Integer> ringsShown(int passedCount, Vec3 racerAt) {
        return renderer.cuePoints(COURSE, passedCount, racerAt).stream()
                .map(RingCueRenderer.CuePoint::ringIndex)
                .distinct()
                .toList();
    }

    private static MapDefinition course(RingType... types) {
        List<Ring> rings = new java.util.ArrayList<>();
        for (int i = 0; i < types.length; i++) {
            rings.add(new Ring(i, new Vec3(0.0, 64.0, i * 20.0), new Vec3(0.0, 0.0, 1.0), 5.0, 10, types[i]));
        }
        return new MapDefinition("cue-run", "cue_arena", new Vec3(0.5, 64.0, -10.0), rings,
                Duration.ofSeconds(30), new BoostConfig(12, 25), new GuideLine(List.of(), 2, 5.0));
    }
}
