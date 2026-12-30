package net.elytrarace.voyager.platform.text;

import net.kyori.adventure.text.Component;

import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.Contract;

/**
 * The answers to commands, including the refusal for a missing permission.
 */
@ApiStatus.Internal
public abstract class CommandMessages {

    private static final String COMMAND_RESTARTED = "voyager.command.restarted";
    private static final String COMMAND_SKIP_TAKEN = "voyager.command.skip.taken";
    private static final String COMMAND_SKIP_REFUSED = "voyager.command.skip.refused";
    private static final String COMMAND_RELOAD_PENDING = "voyager.command.reload.pending";
    private static final String COMMAND_RELOAD_REJECTED = "voyager.command.reload.rejected";
    private static final String COMMAND_RELOAD_FAILED = "voyager.command.reload.failed";
    private static final String COMMAND_RELOAD_DENIED = "voyager.command.reload.denied";
    private static final String COMMAND_DENIED = "voyager.command.denied";
    private static final String COMMAND_RELOAD_PROBLEM = "voyager.command.reload.problem";
    private static final String COMMAND_RELOAD_WARNING = "voyager.command.reload.warning";

    private CommandMessages() {
    }

    /** {@code /race start}'s answer, with the cup's coloured display name. */
    @Contract(pure = true)
    public static Component cupRestarted(Component cupName) {
        return Component.translatable(COMMAND_RESTARTED, cupName);
    }

    /** {@code /race skip}'s answer when a map was actually racing. */
    @Contract(pure = true)
    public static Component skipTaken() {
        return Component.translatable(COMMAND_SKIP_TAKEN);
    }

    /** {@code /race skip}'s answer when nothing was, which is a refusal and not a banked request. */
    @Contract(pure = true)
    public static Component skipRefused() {
        return Component.translatable(COMMAND_SKIP_REFUSED);
    }

    /** {@code /race reload}'s answer when the new catalogue is valid and waits for the next round. */
    @Contract(pure = true)
    public static Component reloadPending() {
        return Component.translatable(COMMAND_RELOAD_PENDING);
    }

    /** {@code /race reload}'s answer when the edit is refused; the problems follow, one message each. */
    @Contract(pure = true)
    public static Component reloadRejected(int problems) {
        return Component.translatable(COMMAND_RELOAD_REJECTED, Component.text(problems));
    }

    /** {@code /race reload}'s answer when the reload itself failed; the cause is in the server log. */
    @Contract(pure = true)
    public static Component reloadFailed() {
        return Component.translatable(COMMAND_RELOAD_FAILED);
    }

    /** One problem of a refused reload, as the line the configuration check prints. */
    @Contract(pure = true)
    public static Component reloadProblem(String line) {
        return Component.translatable(COMMAND_RELOAD_PROBLEM, Component.text(line));
    }

    /** One warning of an applied reload, such as a world that needs a restart. */
    @Contract(pure = true)
    public static Component reloadWarning(String line) {
        return Component.translatable(COMMAND_RELOAD_WARNING, Component.text(line));
    }

    /** The answer to a sender who lacks the permission node a gated command or action needs. */
    @Contract(pure = true)
    public static Component commandDenied() {
        return Component.translatable(COMMAND_DENIED);
    }

    /** {@code /race reload}'s answer to a sender who lacks the reload permission. */
    @Contract(pure = true)
    public static Component reloadDenied() {
        return Component.translatable(COMMAND_RELOAD_DENIED);
    }
}
