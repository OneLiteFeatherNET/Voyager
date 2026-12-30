package net.elytrarace.voyager.platform.world;

import net.minestom.server.instance.Chunk;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.LongSupplier;

import static org.assertj.core.api.Assertions.assertThat;

class InFlightChunkLoadsTest {

    @Test
    void aPendingLoadPastItsDeadlineIsNotQuiet() {
        Duration bound = Duration.ofSeconds(1);
        AtomicLong now = new AtomicLong();
        // Every read moves the clock on by the whole bound, so the deadline has passed by the read that
        // computes what remains. The wait is never entered, so nothing waits in real time.
        LongSupplier clock = () -> now.getAndAdd(bound.toNanos());
        InFlightChunkLoads loads = new InFlightChunkLoads(clock);
        loads.track(new CompletableFuture<Chunk>());

        assertThat(loads.awaitQuiet(bound))
                .describedAs("the bound passed while the load was still pending")
                .isFalse();
    }

    @Test
    void aLoadThatCompletesWhileWaitingMakesTheWaitQuiet() {
        InFlightChunkLoads loads = new InFlightChunkLoads(() -> 0L);
        CompletableFuture<Chunk> load = new CompletableFuture<>();
        loads.track(load);
        CompletableFuture.runAsync(() -> load.complete(null));

        assertThat(loads.awaitQuiet(Duration.ofSeconds(10)))
                .describedAs("the load finished inside the bound, so nothing is in flight")
                .isTrue();
    }

    @Test
    void aZeroBoundReturnsAtOnceWhenTheClockHasNotMoved() {
        InFlightChunkLoads loads = new InFlightChunkLoads(() -> 0L);
        loads.track(new CompletableFuture<Chunk>());

        assertThat(loads.awaitQuiet(Duration.ZERO))
                .describedAs("a zero bound has no time left to wait with, so the answer is given as it stands")
                .isFalse();
    }

    @Test
    void nothingIsInFlightWhenNoLoadWasTracked() {
        assertThat(new InFlightChunkLoads().awaitQuiet(Duration.ZERO)).isTrue();
    }

    @Test
    void aPendingLoadIsNotQuietAtAZeroBound() {
        InFlightChunkLoads loads = new InFlightChunkLoads();
        loads.track(new CompletableFuture<Chunk>());

        assertThat(loads.awaitQuiet(Duration.ZERO))
                .describedAs("a load that has not completed is still in flight")
                .isFalse();
    }

    @Test
    void aCompletedLoadIsNoLongerInFlight() {
        InFlightChunkLoads loads = new InFlightChunkLoads();
        CompletableFuture<Chunk> load = new CompletableFuture<>();
        loads.track(load);

        load.complete(null);

        assertThat(loads.awaitQuiet(Duration.ZERO)).isTrue();
    }

    @Test
    void aFailedLoadIsNoLongerInFlight() {
        InFlightChunkLoads loads = new InFlightChunkLoads();
        CompletableFuture<Chunk> load = new CompletableFuture<>();
        loads.track(load);

        load.completeExceptionally(new IllegalStateException("the loader failed"));

        assertThat(loads.awaitQuiet(Duration.ZERO))
                .describedAs("a load that failed has finished, so nothing is left to wait for")
                .isTrue();
    }
}
