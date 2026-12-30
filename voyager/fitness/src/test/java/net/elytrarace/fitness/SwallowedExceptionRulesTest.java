package net.elytrarace.fitness;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Proves {@link SwallowedCatches} on source fixtures held in memory, one behaviour per test. */
class SwallowedExceptionRulesTest {

    private static List<String> scan(String catchType, String handler) {
        return SwallowedCatches.inSource("Fixture.java", """
                class Fixture {
                    void run() {
                        try {
                            work();
                        } catch (%s failure) {
                            %s
                        }
                    }
                }
                """.formatted(catchType, handler));
    }

    @ParameterizedTest
    @ValueSource(strings = {"Exception", "Throwable", "RuntimeException", "java.lang.Exception",
            "java.io.IOException | RuntimeException"})
    void aSwallowedBroadCatchIsReported(String catchType) {
        assertThat(scan(catchType, "")).containsExactly("Fixture.java#run");
    }

    @ParameterizedTest
    @ValueSource(strings = {"return;", "failure.printStackTrace();", "System.out.println(failure);",
            "report.warn(failure);", "Runnable later = () -> { throw new IllegalStateException(failure); };"})
    void aHandlerThatNeitherLogsNorThrowsIsReported(String handler) {
        assertThat(scan("RuntimeException", handler)).containsExactly("Fixture.java#run");
    }

    @ParameterizedTest
    @ValueSource(strings = {"LOGGER.warn(\"failed\", failure);", "logger.error(\"failed\", failure);",
            "LOGGER.atWarn().setCause(failure).log(\"failed\");", "log.warn(\"failed\");", "Fixture.LOGGER.debug(\"failed\", failure);",
            "executor.execute(() -> LOGGER.warn(\"failed\", failure));", "throw failure;",
            "if (fatal) { throw new IllegalStateException(failure); }"})
    void aHandlerThatLogsOrThrowsPasses(String handler) {
        assertThat(scan("RuntimeException", handler)).isEmpty();
    }

    @Test
    void aSwallowedNarrowCatchPasses() {
        assertThat(scan("NumberFormatException", "")).isEmpty();
    }

    @Test
    void everySwallowingCatchInOneMethodIsReportedSeparately() {
        List<String> found = SwallowedCatches.inSource("Fixture.java", """
                class Fixture {
                    void run() {
                        try { work(); } catch (Exception first) { }
                        try { work(); } catch (Exception second) { }
                    }
                }
                """);

        assertThat(found).containsExactly("Fixture.java#run", "Fixture.java#run");
    }

    @Test
    void aSwallowInALambdaIsReportedUnderTheEnclosingMethod() {
        List<String> found = SwallowedCatches.inSource("Fixture.java", """
                class Fixture {
                    void start() {
                        Runnable task = () -> {
                            try { work(); } catch (Throwable ignored) { }
                        };
                    }
                }
                """);

        assertThat(found).containsExactly("Fixture.java#start");
    }

    @Test
    void aSourceThatDoesNotParseFailsInsteadOfPassing() {
        assertThatThrownBy(() -> SwallowedCatches.inSource("Broken.java", "class {"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Broken.java");
    }
}
