package net.elytrarace.voyager.platform.render;

import net.elytrarace.voyager.api.race.RingType;
import net.minestom.server.particle.Particle;

import java.util.Optional;

/**
 * What the cue of a ring type looks like. The one place that says so.
 *
 * <p>The shortest lives are read from the decompiled Minecraft 26.2 client, package {@code net.minecraft.client.particle}
 * (see {@code docs/reference/particle-lifetimes-26.2.md}):
 *
 * <ul>
 *   <li>{@code FLAME}: {@code RisingParticle}, {@code (int) (8.0 / (random * 0.8 + 0.2)) + 4}, at least 12 ticks.</li>
 *   <li>{@code SNOWFLAKE}: {@code SnowflakeParticle}, {@code (int) (16.0 / (random * 0.8 + 0.2)) + 2}, at least 18
 *       ticks.</li>
 *   <li>{@code HAPPY_VILLAGER}: {@code SuspendedTownParticle}, {@code (int) (20.0 / (random * 0.8 + 0.2))}, at least 20
 *       ticks.</li>
 * </ul>
 *
 * <p>{@code CHECKPOINT} is not {@code COMPOSTER}, which the old server used. {@code ComposterFillProvider} overrides
 * the life to {@code 3 + nextInt(5)}, 3 to 7 ticks, which would need a redraw every tick and leave two points per ring
 * inside the cost of one ring. {@code HAPPY_VILLAGER} is the same class with the same sprite, {@code minecraft:glint},
 * whose green neither of the two recolours, so a racer sees the same green glint; only the life differs.
 *
 * @param particle the particle every point of the cue is drawn with
 * @param shortestLifeTicks the shortest time that particle stays on a client
 */
record RingCueStyle(Particle particle, int shortestLifeTicks) {

    private static final RingCueStyle BOOST = new RingCueStyle(Particle.FLAME, 12);
    private static final RingCueStyle SLOW = new RingCueStyle(Particle.SNOWFLAKE, 18);
    private static final RingCueStyle CHECKPOINT = new RingCueStyle(Particle.HAPPY_VILLAGER, 20);

    /** The look of a type, or empty for a type that has no cue. */
    static Optional<RingCueStyle> of(RingType type) {
        return switch (type) {
            case BOOST -> Optional.of(BOOST);
            case SLOW -> Optional.of(SLOW);
            case CHECKPOINT -> Optional.of(CHECKPOINT);
            case STANDARD -> Optional.empty();
        };
    }
}
