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
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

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

    private final RingOutlineSource source;

    /** The map {@link #outlines} belongs to, or null before the first redraw. */
    private @Nullable MapDefinition outlinedMap;

    /** One outline per ring of {@link #outlinedMap}, by ring position; empty for a ring with no cue. */
    private List<List<Vec3>> outlines = List.of();

    /**
     * @param source the points of a ring's outline
     */
    public RingCueRenderer(RingOutlineSource source) {
        this.source = source;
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
        List<List<Vec3>> current = outlinesOf(map);
        List<CuePoint> points = new ArrayList<>();
        for (int index = Math.max(passedCount, 0); index < map.rings().size(); index++) {
            Ring ring = map.rings().get(index);
            Optional<RingCueStyle> style = RingCueStyle.of(ring.type());
            if (style.isEmpty()) {
                continue;
            }
            for (Vec3 point : current.get(index)) {
                if (point.distanceTo(racerAt) <= REACH_BLOCKS) {
                    points.add(new CuePoint(index, style.get().particle(), point));
                }
            }
        }
        return points;
    }

    /**
     * The outlines of the map being raced. Only one map is held, so a map change or a reloaded catalogue leaves nothing
     * behind. Compared by identity: every racer of a tick is handed the same instance.
     */
    private List<List<Vec3>> outlinesOf(MapDefinition map) {
        if (map != outlinedMap) {
            outlines = map.rings().stream()
                    .map(ring -> RingCueStyle.of(ring.type()).isPresent()
                            ? source.points(ring, POINTS_PER_RING)
                            : List.<Vec3>of())
                    .toList();
            outlinedMap = map;
        }
        return outlines;
    }

    /**
     * Both flags on, as for the racing line: the cue is seen past the client's 32-block cull and by a client set to
     * reduced particles.
     */
    private static SendablePacket packetAt(CuePoint cue) {
        return new ParticlePacket(cue.particle(), true, true, Vectors.toMinestom(cue.at()), Vec.ZERO, 0.0f, 1);
    }
}
