package net.elytrarace.fitness;

import org.junit.jupiter.api.Test;

import java.io.File;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * A broad catch in the rebuild's main code logs or throws, so a failure cannot disappear (debt TD-10).
 */
class SwallowedExceptionTest {

    /**
     * The swallowing catches that predate this rule, one line per catch block, with the reason each one is tolerated.
     * An entry is {@code source path below the source root#method}. A second swallowing catch in a listed method needs
     * its own line, and a line whose catch is gone must be deleted: the list only shrinks.
     */
    private static final List<String> BASELINE = List.of(
            // added as suppressed to the failure the caller rethrows
            "net/elytrarace/voyager/persistence/PostgresCompletionStore.java#rollback",
            // handed to onFailure, which logs a drop or the start of an outage
            "net/elytrarace/voyager/persistence/StatsWriter.java#step",
            // the reload is rejected with the message; the stack trace is lost
            "net/elytrarace/voyager/platform/catalog/CatalogReloader.java#openAndApply",
            // the refusal becomes a problem line of the reload report
            "net/elytrarace/voyager/platform/catalog/CatalogReloader.java#resolveCup",
            // becomes a problem line of the check report; the stack trace is lost
            "net/elytrarace/voyager/platform/catalog/CatalogValidation.java#deepCheck",
            // the refusal becomes a configuration problem
            "net/elytrarace/voyager/platform/rotation/RotationValidation.java#resolveRotation",
            // becomes a problem line of the check report; the stack trace is lost
            "net/elytrarace/voyager/platform/rotation/RotationValidation.java#deepCheck",
            // the answer is marked failed; the cause is lost
            "net/elytrarace/voyager/platform/stats/StatsPersonalBests.java#bestOn",
            // the request is marked failed; the cause is lost
            "net/elytrarace/voyager/platform/stats/StatsRequests.java#read",
            // unregister failure is kept and thrown at the end
            "net/elytrarace/voyager/platform/world/MapInstances.java#discard",
            // loader close failure is kept and thrown at the end
            "net/elytrarace/voyager/platform/world/MapInstances.java#discard",
            // unregister failure is kept and thrown at the end
            "net/elytrarace/voyager/platform/world/MapInstances.java#close",
            // loader close failure is kept and thrown at the end
            "net/elytrarace/voyager/platform/world/MapInstances.java#close",
            // an undecodable chunk is returned as null and counted as unreadable
            "net/elytrarace/voyager/platform/world/RegionCensus.java#decode",
            // CatalogValidation reports the broken catalogue itself
            "net/elytrarace/voyager/server/config/ConfigCheck.java#cupSelectionProblems",
            // no played cup; the catalogue problem is reported by the check
            "net/elytrarace/voyager/server/config/ConfigCheck.java#playedCup",
            // becomes a configuration problem; the stack trace is lost
            "net/elytrarace/voyager/server/config/ConfigCheck.java#lobbyHealthProblems",
            // becomes a failed attempt that keeps only the exception class
            "net/elytrarace/voyager/server/persistence/StatsBinding.java#attempt",
            // the operator gets the message; nothing is logged
            "net/elytrarace/voyager/setup/adapter/ImportCommand.java#importAndSave",
            // added as suppressed to the failure the caller rethrows
            "net/elytrarace/voyager/setup/adapter/ImportCommand.java#discardAfterFailedSave");

    @Test
    void noBroadCatchSwallowsItsExceptionOutsideTheBaseline() {
        List<String> found = scanSourceRoots();

        assertThat(found)
                .as("a catch of Exception, Throwable or RuntimeException must log or throw; handle the new site, "
                        + "and delete the BASELINE line of a site that is fixed")
                .containsExactlyInAnyOrderElementsOf(BASELINE);
    }

    private static List<String> scanSourceRoots() {
        List<Path> roots = Arrays.stream(System.getProperty("voyager.sourceRoots", "").split(File.pathSeparator))
                .filter(entry -> !entry.isBlank())
                .map(Path::of)
                .toList();
        assertThat(roots)
                .as("the build must supply voyager.sourceRoots; an empty list would pass vacuously")
                .isNotEmpty();

        List<String> found = new ArrayList<>();
        roots.forEach(root -> found.addAll(scan(root)));
        return found;
    }

    private static List<String> scan(Path root) {
        try (Stream<Path> files = Files.walk(root)) {
            List<Path> sources = files.filter(file -> file.toString().endsWith(".java")).sorted().toList();
            assertThat(sources).as("sources below %s", root).isNotEmpty();
            List<String> found = new ArrayList<>();
            for (Path source : sources) {
                String name = root.relativize(source).toString().replace(File.separatorChar, '/');
                found.addAll(SwallowedCatches.inSource(name, Files.readString(source)));
            }
            return found;
        } catch (IOException exception) {
            throw new UncheckedIOException(exception);
        }
    }
}
