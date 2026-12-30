package net.elytrarace.voyager.server.persistence;

import net.elytrarace.voyager.api.config.DatabaseConfig;
import net.elytrarace.voyager.api.race.GameMode;
import net.elytrarace.voyager.api.stats.CupCompletion;
import net.elytrarace.voyager.api.stats.LeaderboardEntry;
import net.elytrarace.voyager.api.stats.PlayerProfile;
import net.elytrarace.voyager.api.stats.RaceCompletion;
import net.elytrarace.voyager.api.stats.StatsReader;
import net.elytrarace.voyager.persistence.CompletionStore;
import net.elytrarace.voyager.persistence.StatsLog;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * The connection pool of the statistics binding and the stop path, with fakes only: a store and a reader that do nothing,
 * a pool closer that counts its calls, and a clock the test controls. No thread is started and no wall clock is read, so
 * the attempt to open the database runs on the test's thread, and "the shutdown begins while the opening is in flight" is
 * reproduced by calling {@link StatsBinding#shutdown} from inside the opener. The narrower overlap, a shutdown after the
 * first stop check of the binding, is placed there with {@code beforePoolPublished}.
 */
class StatsPoolCloseTest {

    private static final Instant NOW = Instant.parse("2026-10-14T10:00:00Z");

    private static final StatsLog QUIET = new StatsLog() {
        @Override
        public void warn(String message) {
            // The binding's own log lines are not under test here.
        }

        @Override
        public void error(String message) {
            // The binding's own log lines are not under test here.
        }
    };

    @Test
    void aPoolThatOpensAfterShutdownBeganIsClosedExactlyOnce() {
        AtomicInteger poolCloses = new AtomicInteger();
        StatsBinding binding = bufferingWithLateOpen(poolCloses);

        binding.attemptOpen();

        assertThat(poolCloses.get())
                .as("the pool opened after shutdown began has no later close, so the binding must close it once itself")
                .isEqualTo(1);
    }

    @Test
    void aPoolOpenBeforeShutdownIsClosedOnceWhenShutdownIsCalledTwice() {
        AtomicInteger poolCloses = new AtomicInteger();
        StatsBinding binding = StatsBinding.of(enabled(), new FixedClock(NOW), QUIET,
                (config, log) -> new OpenResult.Ready(new NoStore(), new NoReader(), poolCloses::incrementAndGet));

        binding.shutdown(StatsBinding.SHUTDOWN_DRAIN);
        binding.shutdown(StatsBinding.SHUTDOWN_DRAIN);

        assertThat(poolCloses.get())
                .as("the pool is closed by the first shutdown, and a second shutdown must not close it again")
                .isEqualTo(1);
    }

    @Test
    void attemptOpenReportsFalseWhenTheDatabaseOpensAfterShutdownBegan() {
        AtomicInteger poolCloses = new AtomicInteger();
        StatsBinding binding = bufferingWithLateOpen(poolCloses);

        boolean usable = binding.attemptOpen();

        assertThat(usable)
                .as("a database that opens after the stop began is not used, so the attempt must report it unavailable")
                .isFalse();
    }

    @Test
    void aShutdownBetweenTheStopCheckAndThePublishingOfThePoolStillClosesItOnce() {
        AtomicInteger poolCloses = new AtomicInteger();
        StatsBinding binding = bufferingThenOpen(poolCloses);
        binding.beforePoolPublished(() -> binding.shutdown(StatsBinding.SHUTDOWN_DRAIN));

        boolean usable = binding.attemptOpen();

        assertThat(poolCloses.get())
                .as("the shutdown found no pool yet, so the binding must take it back and close it once itself")
                .isEqualTo(1);
        assertThat(usable)
                .as("a database whose stop began while it was being bound is not used")
                .isFalse();
    }

    /** A binding that fails to open at boot (buffering) and opens on its second attempt. */
    private static StatsBinding bufferingThenOpen(AtomicInteger poolCloses) {
        AtomicInteger attempts = new AtomicInteger();
        return StatsBinding.of(enabled(), new FixedClock(NOW), QUIET, (config, log) -> attempts.incrementAndGet() == 1
                ? new OpenResult.Failed("the first connection was refused")
                : new OpenResult.Ready(new NoStore(), new NoReader(), poolCloses::incrementAndGet));
    }

    /**
     * A binding that fails to open at boot (buffering), whose second opening attempt runs the shutdown first and then
     * returns an open database with a pool that counts its closes into {@code poolCloses}.
     */
    private static StatsBinding bufferingWithLateOpen(AtomicInteger poolCloses) {
        AtomicReference<StatsBinding> holder = new AtomicReference<>();
        AtomicInteger attempts = new AtomicInteger();
        StatsBinding binding = StatsBinding.of(enabled(), new FixedClock(NOW), QUIET, (config, log) -> {
            if (attempts.incrementAndGet() == 1) {
                return new OpenResult.Failed("the first connection was refused");
            }
            holder.get().shutdown(StatsBinding.SHUTDOWN_DRAIN);
            return new OpenResult.Ready(new NoStore(), new NoReader(), poolCloses::incrementAndGet);
        });
        holder.set(binding);
        return binding;
    }

    private static DatabaseConfig enabled() {
        return DatabaseConfig.from(Map.of(
                DatabaseConfig.KEY_PERSISTENCE, "on",
                DatabaseConfig.KEY_URL, "jdbc:postgresql://db.example.invalid:5432/voyager",
                DatabaseConfig.KEY_USER, "voyager",
                DatabaseConfig.KEY_PASSWORD, "not-a-real-password"));
    }

    /** A store that accepts every write and keeps nothing; no write is made in these tests. */
    private record NoStore() implements CompletionStore {

        @Override
        public void writeRace(RaceCompletion completion) {
            // No write is made in these tests.
        }

        @Override
        public void writeCup(CupCompletion completion) {
            // No write is made in these tests.
        }
    }

    private static final class NoReader implements StatsReader {

        @Override
        public PlayerProfile profile(UUID playerId) {
            throw new AssertionError("no read is made in these tests");
        }

        @Override
        public Optional<UUID> findPlayer(String name) {
            throw new AssertionError("no read is made in these tests");
        }

        @Override
        public List<LeaderboardEntry> topTimes(String mapKey, String layoutVersion, GameMode mode, int limit) {
            throw new AssertionError("no read is made in these tests");
        }
    }

    /** A clock that does not move on its own. */
    private static final class FixedClock extends Clock {

        private final Instant now;

        FixedClock(Instant now) {
            this.now = now;
        }

        @Override
        public ZoneId getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(ZoneId zone) {
            return this;
        }

        @Override
        public Instant instant() {
            return now;
        }
    }
}
