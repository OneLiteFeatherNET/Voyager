package net.elytrarace.voyager.platform.render;

import net.elytrarace.voyager.api.math.Vec3;
import net.elytrarace.voyager.api.race.Ring;

import java.util.List;

/**
 * Where {@link RingCueRenderer} gets a ring's outline from. It is handed in because the drawing packages of the platform
 * do not depend on the race module, which computes outlines.
 */
@FunctionalInterface
public interface RingOutlineSource {

    /**
     * @param ring the ring to outline
     * @param count how many points to return
     * @return the points on the ring's outline, in order round the ring
     */
    List<Vec3> points(Ring ring, int count);
}
