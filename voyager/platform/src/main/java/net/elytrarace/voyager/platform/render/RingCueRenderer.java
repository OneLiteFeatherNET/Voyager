package net.elytrarace.voyager.platform.render;

import net.elytrarace.voyager.api.math.Vec3;
import net.elytrarace.voyager.api.race.MapDefinition;
import net.elytrarace.voyager.api.race.Ring;
import net.elytrarace.voyager.platform.convert.Vectors;
import net.minestom.server.coordinate.Point;
import net.minestom.server.coordinate.Vec;
import net.minestom.server.entity.Player;
import net.minestom.server.network.packet.server.SendablePacket;
import net.minestom.server.network.packet.server.play.ParticlePacket;
import net.minestom.server.particle.Particle;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.BiFunction;

/**
 * Draws one racer the cue of each ring ahead of them that is not a plain ring: its outline, in the particle of its type.
 *
 * <p>Per racer, like the racing line, because two racers have passed different rings. A ring the racer has passed is not
 * drawn; a ring they flew past without passing still is. Only points within {@link #REACH_BLOCKS} of the racer are sent.
 *
 * <p>The line and the cues share one packet budget (ADR-0030). One ring costs a racer
 * {@code POINTS_PER_RING * 20 / REFRESH_TICKS} packets a second, 53.3.
 */
public final class RingCueRenderer {

    /**
     * How far from the racer a point of a cue may be and still be sent, in blocks.
     *
     * <p>120, not the proposed 128. At 128 the line and the cues together send the worst of sixteen racers on the shipped
     * 35-ring course 2,006 packets a second, over the limit of 2,000. The design lowers the reach, not the budget, and
     * allows 96 to 128.
     */
    static final double REACH_BLOCKS = 120.0;

    /** Points on a ring's outline, whatever its size. */
    static final int POINTS_PER_RING = 16;

    /** Ticks between two redraws: half the shortest life of the shortest-lived look. See {@link RingCueStyle}. */
    static final int REFRESH_TICKS = 6;

    /** Keyed by the ring's value, so a reloaded map that moved a ring gets a new outline. */
    private final Map<Ring, List<Vec3>> outlines = new HashMap<>();

    private final BiFunction<Ring, Integer, List<Vec3>> outline;

    /**
     * @param outline the points of a ring's outline, given the ring and how many points to return. It is handed in
     *     because the drawing packages of the platform do not depend on the race module.
     */
    public RingCueRenderer(BiFunction<Ring, Integer, List<Vec3>> outline) {
        this.outline = outline;
    }

    /** One point of one ring's cue. */
    record CuePoint(int ringIndex, Particle particle, Vec3 at) {
    }

    /**
     * Draws the racer the cues of their rings, if this tick is one they are redrawn on.
     *
     * @param racer who to send the particles to
     * @param map the course being raced
     * @param passedCount how many rings this racer has passed; rings below this index are not drawn
     * @param gameTick the race clock's tick, which the refresh interval is counted in
     */
    public void render(Player racer, MapDefinition map, int passedCount, long gameTick) {
        if (gameTick % REFRESH_TICKS != 0) {
            return;
        }
        Point position = racer.getPosition();
        List<SendablePacket> packets = new ArrayList<>();
        for (CuePoint cue : cuePoints(map, passedCount, new Vec3(position.x(), position.y(), position.z()))) {
            packets.add(packetAt(cue));
        }
        if (!packets.isEmpty()) {
            racer.sendPackets(packets);
        }
    }

    /** The points a racer at {@code racerAt} with {@code passedCount} rings passed is sent on one redraw. */
    List<CuePoint> cuePoints(MapDefinition map, int passedCount, Vec3 racerAt) {
        List<CuePoint> points = new ArrayList<>();
        for (int index = Math.max(passedCount, 0); index < map.rings().size(); index++) {
            Ring ring = map.rings().get(index);
            Optional<RingCueStyle> style = RingCueStyle.of(ring.type());
            if (style.isEmpty()) {
                continue;
            }
            for (Vec3 point : outlines.computeIfAbsent(ring, key -> outline.apply(key, POINTS_PER_RING))) {
                if (point.distanceTo(racerAt) <= REACH_BLOCKS) {
                    points.add(new CuePoint(index, style.get().particle(), point));
                }
            }
        }
        return points;
    }

    /**
     * Both flags on, as for the racing line: the cue is seen past the client's 32-block cull and by a client set to
     * reduced particles.
     */
    private static SendablePacket packetAt(CuePoint cue) {
        return new ParticlePacket(cue.particle(), true, true, Vectors.toMinestom(cue.at()), Vec.ZERO, 0.0f, 1);
    }
}
