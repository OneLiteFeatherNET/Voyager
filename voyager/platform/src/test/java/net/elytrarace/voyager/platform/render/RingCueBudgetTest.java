package net.elytrarace.voyager.platform.render;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParser;
import net.elytrarace.voyager.api.math.Vec3;
import net.elytrarace.voyager.api.race.MapDefinition;
import net.elytrarace.voyager.platform.catalog.adapter.MapDefinitionAdapter;
import net.elytrarace.voyager.platform.catalog.adapter.Vec3Adapter;
import net.elytrarace.voyager.race.cue.RingOutline;
import net.minestom.server.coordinate.Pos;
import net.minestom.server.entity.Player;
import net.minestom.server.instance.Instance;
import net.minestom.server.network.packet.server.play.ParticlePacket;
import net.minestom.testing.Collector;
import net.minestom.testing.Env;
import net.minestom.testing.EnvTest;
import net.minestom.testing.TestConnection;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * The line and the ring cues together on the shipped 35-ring course, against the owner's budget of 30,000 particle
 * packets a second in total and 2,000 for one racer (ADR-0030), and the cues alone against the reserve the line left.
 *
 * <p>Sixteen racers stand at every second ring. For the cues alone, each has passed one ring fewer than the ring they
 * stand on, so the ring behind them is a missed ring that is still drawn. For the line and the cues together, each has
 * passed the rings behind them, which is the spread the racing line's own budget test uses.
 */
@EnvTest
class RingCueBudgetTest {

    private static final int RACERS = 16;
    private static final int SECONDS = 3;

    /** The line's own figures, which leave the reserve the cues are measured against. */
    @Test
    void theLineAloneSendsTheMeasuredNumberOfPackets(Env env) {
        List<Long> line = packetsPerSecond(env, true, false, 0);

        assertThat(line.stream().mapToLong(Long::longValue).max().orElseThrow())
                .as("line packets per second to the worst racer, %s", line)
                .isEqualTo(1_793);
        assertThat(line.stream().mapToLong(Long::longValue).sum())
                .as("line packets per second in total, %s", line)
                .isEqualTo(16_324);
    }

    /**
     * Every racer's figure is named, so a racer who stops being sent cues fails the test. A racer with no cued ring
     * within reach is sent none.
     */
    @Test
    void theCuesStayInsideTheReserveTheLineLeaves(Env env) {
        List<Long> cues = packetsPerSecond(env, false, true, 1);

        assertThat(cues).as("cue packets per second per racer").containsExactly(106L, 53L, 183L, 160L, 106L, 0L, 160L, 193L, 160L, 106L, 53L, 53L, 106L, 53L, 106L, 53L);
        assertThat(cues).as("cue packets per second per racer").allMatch(sent -> sent <= 300);
        assertThat(cues.stream().mapToLong(Long::longValue).sum())
                .as("cue packets per second in total, per racer %s", cues)
                .isLessThanOrEqualTo(14_900);
    }

    /** The worst racer was measured at 1,976; the band's lower end fails a run in which packets went missing. */
    @Test
    void theLineAndTheCuesTogetherStayInsideTheBudget(Env env) {
        List<Long> both = packetsPerSecond(env, true, true, 0);

        assertThat(both).as("line and cue packets per second per racer")
                .allSatisfy(sent -> assertThat(sent).isPositive().isLessThanOrEqualTo(2_000));
        assertThat(both.stream().mapToLong(Long::longValue).max().orElseThrow())
                .as("line and cue packets per second to the worst racer, %s", both)
                .isBetween(1_900L, 2_000L);
        assertThat(both.stream().mapToLong(Long::longValue).sum())
                .as("line and cue packets per second in total, per racer %s", both)
                .isLessThanOrEqualTo(30_000);
    }

    private static List<Long> packetsPerSecond(Env env, boolean withLine, boolean withCues, int missed) {
        MapDefinition shipped = readShippedCourse();
        int step = (shipped.rings().size() - 1) / RACERS;
        Instance instance = env.createFlatInstance();
        loadChunksAround(instance, shipped);

        List<Player> players = new ArrayList<>();
        List<Collector<ParticlePacket>> incoming = new ArrayList<>();
        for (int i = 0; i < RACERS; i++) {
            Vec3 at = shipped.rings().get(i * step).center();
            TestConnection connection = env.createConnection();
            players.add(connection.connect(instance, new Pos(at.x(), at.y(), at.z())));
            incoming.add(connection.trackIncoming(ParticlePacket.class));
        }

        GuideLineRenderer line = new GuideLineRenderer();
        RingCueRenderer cues = new RingCueRenderer(RingOutline::points);
        for (int tick = 0; tick < SECONDS * 20; tick++) {
            for (int i = 0; i < RACERS; i++) {
                int passed = Math.max(i * step - missed, 0);
                if (withLine) {
                    line.render(players.get(i), shipped, passed, tick);
                }
                if (withCues) {
                    cues.render(players.get(i), shipped, passed, tick);
                }
            }
        }
        return incoming.stream().map(packets -> (long) packets.collect().size() / SECONDS).toList();
    }

    private static void loadChunksAround(Instance instance, MapDefinition course) {
        for (var ring : course.rings()) {
            instance.loadChunk(Math.floorDiv((int) Math.floor(ring.center().x()), 16),
                    Math.floorDiv((int) Math.floor(ring.center().z()), 16)).join();
        }
    }

    private static MapDefinition readShippedCourse() {
        try (InputStream file = Objects.requireNonNull(
                RingCueBudgetTest.class.getResourceAsStream("/budget/blue_and_red.json"),
                "the build copies the shipped course onto the test classpath")) {
            Gson gson = new GsonBuilder()
                    .registerTypeAdapter(Vec3.class, new Vec3Adapter())
                    .registerTypeAdapter(MapDefinition.class, new MapDefinitionAdapter())
                    .create();
            return gson.fromJson(JsonParser.parseString(new String(file.readAllBytes(), StandardCharsets.UTF_8)),
                    MapDefinition.class);
        } catch (IOException e) {
            throw new UncheckedIOException("the shipped course must be readable from the test classpath", e);
        }
    }
}
