package net.elytrarace.voyager.race.flow;

import net.elytrarace.voyager.api.race.CupDefinition;
import net.elytrarace.voyager.api.race.GameMode;

import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * The lobby countdown in units: a state machine counts ticks, the racer reads whole seconds, and
 * issue #101 was the two being mixed up (the HUD showed 02:00 after six real seconds). Every test
 * drives the lobby with explicit 50 ms steps, one tick at 20 TPS, from a fresh state. Nothing reads
 * the wall clock or sleeps.
 */
class LobbyCountdownUnitsTest {

    private static final int TICKS_PER_SECOND = 20;
    private static final Duration TICK = Duration.ofMillis(50);
    private static final long LOBBY_SECONDS = 6;
    private static final int LOBBY_TICKS = (int) (LOBBY_SECONDS * TICKS_PER_SECOND);

    private static final RaceTimings TIMINGS = new RaceTimings(
            Duration.ofSeconds(LOBBY_SECONDS), Duration.ofSeconds(20), Duration.ofSeconds(3), Duration.ofSeconds(7));
    private static final CupDefinition CUP = new CupDefinition(
            "countdown-cup", List.of("sky-loop", "canyon-run"), GameMode.RACE);

    @Test
    void theDisplayedCountStepsDownFromTheLobbyLengthHoldingEachSecondForTwentyTicks() {
        List<Long> shown = new ArrayList<>();
        RaceState state = RaceState.initial();
        for (int tick = 0; tick < LOBBY_TICKS; tick++) {
            shown.add(SecondsUntilGo.wholeSecondsUp(SecondsUntilGo.remaining(state, TIMINGS)));
            state = RaceStateMachine.advance(state, CUP, TIMINGS, TICK, false);
        }

        List<Long> expected = new ArrayList<>();
        for (long second = LOBBY_SECONDS; second >= 1; second--) {
            for (int tick = 0; tick < TICKS_PER_SECOND; tick++) {
                expected.add(second);
            }
        }
        assertThat(shown)
                .as("over the %d lobby ticks the count must step %d, %d, ... 1, each held for %d ticks",
                        LOBBY_TICKS, LOBBY_SECONDS, LOBBY_SECONDS - 1, TICKS_PER_SECOND)
                .containsExactlyElementsOf(expected);
    }

    @Test
    void theLobbyEndsOnTheExactTickThatReachesItsLengthInTicks() {
        RaceState state = RaceState.initial();
        for (int tick = 1; tick < LOBBY_TICKS; tick++) {
            state = RaceStateMachine.advance(state, CUP, TIMINGS, TICK, false);
            assertThat(state.phase())
                    .as("after %d of the %d lobby ticks the lobby still holds", tick, LOBBY_TICKS)
                    .isEqualTo(RacePhase.LOBBY);
        }

        state = RaceStateMachine.advance(state, CUP, TIMINGS, TICK, false);

        assertThat(state.phase())
                .as("the %dth tick is the one that reaches the %d s lobby", LOBBY_TICKS, LOBBY_SECONDS)
                .isEqualTo(RacePhase.GAME);
        assertThat(state.inPhase())
                .as("the lobby ends exactly on its length, so no overshoot is carried into the game")
                .isEqualTo(Duration.ZERO);
    }

    @Test
    void theFirstDisplayedCountIsTheLobbyLengthInSecondsNotItsTickCount() {
        RaceState first = RaceState.initial();
        assertThat(SecondsUntilGo.wholeSecondsUp(SecondsUntilGo.remaining(first, TIMINGS)))
                .as("a %d s lobby with no time elapsed reads %d, not its %d ticks",
                        LOBBY_SECONDS, LOBBY_SECONDS, LOBBY_TICKS)
                .isEqualTo(LOBBY_SECONDS);

        RaceState afterOneTick = RaceStateMachine.advance(first, CUP, TIMINGS, TICK, false);
        assertThat(SecondsUntilGo.wholeSecondsUp(SecondsUntilGo.remaining(afterOneTick, TIMINGS)))
                .as("one 50 ms tick into the lobby it still reads %d, the count has not yet stepped", LOBBY_SECONDS)
                .isEqualTo(LOBBY_SECONDS);
    }
}
