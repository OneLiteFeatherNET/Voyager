package net.elytrarace.voyager.platform.cup;

import net.elytrarace.voyager.api.math.Vec3;
import net.elytrarace.voyager.api.race.BoostConfig;
import net.elytrarace.voyager.api.race.CupDefinition;
import net.elytrarace.voyager.api.race.GameMode;
import net.elytrarace.voyager.api.race.GuideLine;
import net.elytrarace.voyager.api.race.MapDefinition;
import net.elytrarace.voyager.api.race.Ring;
import net.elytrarace.voyager.api.race.RingType;
import net.elytrarace.voyager.api.stats.CupCompletion;
import net.elytrarace.voyager.api.stats.RaceCompletion;
import net.elytrarace.voyager.api.stats.RaceRecorder;
import net.elytrarace.voyager.api.stats.RacerRun;
import net.elytrarace.voyager.platform.catalog.CatalogHolder;
import net.elytrarace.voyager.platform.catalog.CatalogSnapshot;
import net.elytrarace.voyager.platform.catalog.LoadedCatalog;
import net.elytrarace.voyager.platform.collision.MinestomCollisionSpace;
import net.elytrarace.voyager.platform.flight.FireworkBoostTracker;
import net.elytrarace.voyager.platform.flight.FlightTracker;
import net.elytrarace.voyager.platform.tick.FlightTickDriver;
import net.elytrarace.voyager.platform.world.CurrentMapBlocks;
import net.elytrarace.voyager.platform.world.MapInstances;
import net.elytrarace.voyager.platform.world.SynchronousChunkLoader;
import net.elytrarace.voyager.race.flow.RaceTimings;
import net.minestom.server.coordinate.Pos;
import net.minestom.server.entity.Player;
import net.minestom.server.instance.Instance;
import net.minestom.server.instance.InstanceContainer;
import net.minestom.server.instance.InstanceManager;
import net.minestom.server.instance.block.Block;
import net.minestom.server.network.packet.server.play.EntityVelocityPacket;
import net.minestom.server.network.packet.server.play.ParticlePacket;
import net.minestom.server.particle.Particle;
import net.minestom.server.world.DimensionType;
import net.minestom.testing.Collector;
import net.minestom.testing.Env;
import net.minestom.testing.EnvTest;
import net.minestom.testing.TestConnection;
import net.onelitefeather.falco.anvil.FalcoAnvilLoader;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * The ring cues inside a running cup, on a live server and ticked explicitly: the race draws them to its racers, and
 * the same flight has the same result whether they are drawn or not.
 */
@EnvTest
class CupSessionRingCueTest {

    private static final String WORLD = "cue_world";
    private static final String MAP_NAME = "cue-map";
    private static final String CUP_NAME = "cue_tour";
    private static final Vec3 SPAWN = new Vec3(3.5, 65.0, 5.5);
    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-10-13T10:00:00Z"), ZoneOffset.UTC);
    private static final RaceTimings TIMINGS = new RaceTimings(
            Duration.ofSeconds(1), Duration.ofSeconds(10), Duration.ofSeconds(1), Duration.ofSeconds(1));
    private static final int BUDGET = 2_000;

    private static final MapDefinition MAP = new MapDefinition(MAP_NAME, WORLD, SPAWN,
            List.of(ring(0, 10, RingType.BOOST), ring(1, 20, RingType.SLOW), ring(2, 30, RingType.CHECKPOINT),
                    ring(3, 40, RingType.STANDARD)),
            Duration.ofMillis(400), new BoostConfig(4, 9), new GuideLine(List.of(), 2, 1.0));

    private static final CupDefinition CUP = new CupDefinition(CUP_NAME, List.of(MAP_NAME), GameMode.RACE);

    @TempDir
    Path tempDir;

    private final List<Player> online = new ArrayList<>();

    /** What one flight of the course left behind. */
    private record Flight(RacerRun run, List<Vec3> velocitiesSent, List<Particle> particles) {
    }

    @Test
    void aRacingRacerIsDrawnTheCuesAndAPlayerWithoutARunIsNot(Env env) throws IOException {
        List<Collector<ParticlePacket>> spectator = new ArrayList<>();

        Flight flight = fly(env, "drawn", true, spectator);

        assertThat(flight.particles()).contains(Particle.FLAME, Particle.SNOWFLAKE, Particle.HAPPY_VILLAGER);
        assertThat(spectator.getFirst().collect()).extracting(ParticlePacket::particle)
                .as("particles sent to a player who holds no run")
                .doesNotContain(Particle.FLAME, Particle.SNOWFLAKE, Particle.HAPPY_VILLAGER);
    }

    @Test
    void theSameFlightHasTheSameResultWithAndWithoutCues(Env env) throws IOException {
        Flight with = fly(env, "with", true, new ArrayList<>());
        Flight without = fly(env, "without", false, new ArrayList<>());

        assertThat(with.particles()).as("the run with cues drew them").contains(Particle.FLAME);
        assertThat(without.particles()).as("the run without cues drew none").doesNotContain(Particle.FLAME);
        assertThat(with.run().ringsPassed()).isEqualTo(4);
        assertThat(with.velocitiesSent()).as("boost and slow wrote a velocity").isNotEmpty();
        assertThat(with.velocitiesSent()).isEqualTo(without.velocitiesSent());
        assertThat(with.run()).usingRecursiveComparison().ignoringFields("playerId", "name").isEqualTo(without.run());
    }

    /** Flies the whole course on a fresh cup, one ring every two ticks, and takes the racer out again. */
    private Flight fly(Env env, String attempt, boolean cues, List<Collector<ParticlePacket>> spectator)
            throws IOException {
        Path worlds = tempDir.resolve(attempt).resolve("worlds");
        writeWorld(env, worlds);
        List<RaceCompletion> completions = new ArrayList<>();
        try (MapInstances instances = new MapInstances(env.process().instance(), worlds)) {
            RaceRuns runs = new RaceRuns();
            MapTransition transition = new MapTransition(instances, runs, new SynchronousChunkLoader());
            CatalogHolder holder = new CatalogHolder(new LoadedCatalog(
                    new CatalogSnapshot(Map.of(MAP_NAME, MAP), Map.of(CUP_NAME, CUP)), CUP, Instant.EPOCH));
            CurrentMapBlocks blocks = new CurrentMapBlocks();
            FireworkBoostTracker boosts = new FireworkBoostTracker();
            FlightTickDriver driver = new FlightTickDriver(new LivePlayerSampler(() -> online, boosts),
                    new FlightTracker(), new MinestomCollisionSpace(blocks));
            CupSession session = new CupSession(holder, instances, transition, runs, driver, blocks, boosts, TIMINGS,
                    Duration.ofMillis(50), () -> online, recordingTo(completions), CLOCK);
            if (!cues) {
                session.switchOffRingCues();
            }

            Instance world = instances.forWorld(WORLD);
            world.loadChunk(0, 0).join();
            TestConnection connection = env.createConnection();
            Player racer = connection.connect(world, new Pos(SPAWN.x(), SPAWN.y(), SPAWN.z()));
            online.add(racer);
            session.start(false);
            tickUntil(env, session, () -> session.describe().contains("phase GAME")
                    && !session.describe().contains("no run"));

            TestConnection late = env.createConnection();
            Player watcher = late.connect(racer.getInstance(), new Pos(SPAWN.x(), SPAWN.y(), SPAWN.z()));
            online.add(watcher);
            spectator.add(late.trackIncoming(ParticlePacket.class));

            Collector<ParticlePacket> particles = connection.trackIncoming(ParticlePacket.class);
            Collector<EntityVelocityPacket> velocities = connection.trackIncoming(EntityVelocityPacket.class);
            racer.setFlyingWithElytra(true);
            for (double z : new double[] {9, 9, 11, 19, 21, 29, 31, 39, 41}) {
                for (int tick = 0; tick < 4; tick++) {
                    racer.teleport(new Pos(SPAWN.x(), SPAWN.y() + 8, SPAWN.z() + z)).join();
                    tick(env, session);
                }
            }
            for (int tick = 0; tick < BUDGET && !session.cupFinished(); tick++) {
                tick(env, session);
                session.requestSkip();
            }
            assertThat(completions).as("completions of the flight").hasSize(1);
            RacerRun run = completions.getFirst().racers().stream()
                    .filter(entry -> entry.playerId().equals(racer.getUuid()))
                    .findFirst()
                    .orElseThrow();
            Flight flight = new Flight(run,
                    velocities.collect().stream()
                            .map(packet -> new Vec3(packet.velocity().x(), packet.velocity().y(),
                                    packet.velocity().z()))
                            .toList(),
                    particles.collect().stream().map(ParticlePacket::particle).distinct().toList());
            online.forEach(player -> player.remove(true));
            online.clear();
            return flight;
        }
    }

    private static RaceRecorder recordingTo(List<RaceCompletion> completions) {
        return new RaceRecorder() {
            @Override
            public void recordRace(RaceCompletion completion) {
                completions.add(completion);
            }

            @Override
            public void recordCup(CupCompletion completion) {
                // Only the map's completion is compared.
            }
        };
    }

    private static void tick(Env env, CupSession session) {
        session.advancePhase();
        env.tick();
    }

    private static void tickUntil(Env env, CupSession session, java.util.function.BooleanSupplier reached) {
        for (int tick = 0; tick < BUDGET && !reached.getAsBoolean(); tick++) {
            tick(env, session);
        }
        assertThat(reached.getAsBoolean()).as("reached within %s ticks", BUDGET).isTrue();
    }

    private static Ring ring(int index, double ahead, RingType type) {
        return new Ring(index, SPAWN.plus(new Vec3(0, 8, ahead)), new Vec3(0, 0, 1), 6.0, 10, type);
    }

    /** Writes a world with one floor block under the spawn, through a Falco loader of its own. */
    private void writeWorld(Env env, Path worlds) throws IOException {
        InstanceManager manager = env.process().instance();
        FalcoAnvilLoader writer = FalcoAnvilLoader.builder()
                .build(worlds.resolve(WORLD), DimensionType.OVERWORLD.key());
        InstanceContainer instance = manager.createInstanceContainer(DimensionType.OVERWORLD, writer);
        int x = (int) Math.floor(SPAWN.x());
        int y = (int) Math.floor(SPAWN.y()) - 1;
        int z = (int) Math.floor(SPAWN.z());
        try {
            instance.loadChunk(x >> 4, z >> 4).join();
            instance.setBlock(x, y, z, Block.GOLD_BLOCK);
            instance.saveChunksToStorage().join();
        } finally {
            manager.unregisterInstance(instance);
            writer.close();
        }
    }
}
