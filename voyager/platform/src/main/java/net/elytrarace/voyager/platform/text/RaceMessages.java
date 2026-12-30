package net.elytrarace.voyager.platform.text;

import net.kyori.adventure.text.Component;

import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.Contract;

import java.time.Duration;
import java.util.OptionalInt;

/**
 * The lines of a map being raced: start, finish, resets and the names of the racers.
 */
@ApiStatus.Internal
public abstract class RaceMessages {

    private static final String COUNTDOWN_DIGIT = "voyager.countdown.digit";
    private static final String COUNTDOWN_GO = "voyager.countdown.go";
    private static final String GO_JUMP = "voyager.race.go.jump";
    private static final String MAP_BANNER = "voyager.map.banner";
    private static final String RACE_FINISHED = "voyager.race.finished";
    private static final String JOINED_MID_CUP = "voyager.race.joined.midcup";
    private static final String RING_MISSED = "voyager.race.ring.missed";
    private static final String COM_RACER_NAME = "voyager.com.racer.name";
    private static final String COM_RACER_FINISHED = "voyager.com.racer.finished";
    private static final String RESET_TITLE_OUT_OF_BOUNDS = "voyager.reset.title.outofbounds";
    private static final String RESET_TITLE_LANDED = "voyager.reset.title.landed";
    private static final String RESET_TARGET_CHECKPOINT = "voyager.reset.target.checkpoint";
    private static final String RESET_TARGET_START = "voyager.reset.target.start";
    private static final String MAP_INTRO_AUTHORS = "voyager.map.intro.authors";
    private static final String CUP_DEPARTED = "voyager.result.cup.departed";

    private RaceMessages() {
    }

    /** One digit of the start countdown. */
    @Contract(pure = true)
    public static Component countdownDigit(int digit) {
        return Component.translatable(COUNTDOWN_DIGIT, Component.text(digit));
    }

    /** The word on the screen at the instant of the launch. */
    @Contract(pure = true)
    public static Component go() {
        return Component.translatable(COUNTDOWN_GO);
    }

    /** The subtitle under GO: how the racer takes off. */
    @Contract(pure = true)
    public static Component goJump() {
        return Component.translatable(GO_JUMP);
    }

    /**
     * The subtitle of a map's intro title: "by" and the authors, joined with commas, in the racer's language.
     *
     * @param authors the authors' names as one line of text
     */
    @Contract(pure = true)
    public static Component mapIntroSubtitle(String authors) {
        return Component.translatable(MAP_INTRO_AUTHORS, Component.text(authors));
    }

    /** The line that announces a map, broadcast when its countdown begins. */
    @Contract(pure = true)
    public static Component mapBanner(int mapNumber, int mapCount, Component mapName, int ringCount,
            Duration referenceTime) {
        return Component.translatable(MAP_BANNER,
                Component.text(mapNumber),
                Component.text(mapCount),
                mapName,
                Component.text(ringCount),
                Component.text(RaceTimeFormat.whole(referenceTime)));
    }

    /** Sent to the one racer who has just crossed the last ring. */
    @Contract(pure = true)
    public static Component finished(Component mapName, Duration time) {
        return Component.translatable(RACE_FINISHED,
                mapName,
                Component.text(RaceTimeFormat.tenths(time)));
    }

    /**
     * Sent to a player who joins while a cup is already running.
     *
     * <p>One string, and it closes a real hole: such a player stands in a racing world with no run,
     * no elytra behaviour and — until this line — no explanation of either.
     */
    @Contract(pure = true)
    public static Component joinedMidCup() {
        return Component.translatable(JOINED_MID_CUP);
    }

    /**
     * The action bar line for a ring that was skipped: the ring's number, counted from one.
     *
     * @param ringNumber the missed ring, from one
     */
    @Contract(pure = true)
    public static Component ringMissed(int ringNumber) {
        return Component.translatable(RING_MISSED, Component.text(ringNumber));
    }

    /**
     * The name a computer racer is shown under, above its body and in the tab list: {@code COM n}.
     *
     * @param number the computer racer's number, counted from one
     */
    @Contract(pure = true)
    public static Component computerRacerName(int number) {
        return Component.translatable(COM_RACER_NAME, Component.text(number));
    }

    /**
     * The line sent to every human racer when a computer racer finishes a map: its name and its time.
     *
     * @param number the computer racer's number, counted from one
     * @param time the time it finished the map in
     */
    @Contract(pure = true)
    public static Component computerRacerFinished(int number, Duration time) {
        return Component.translatable(COM_RACER_FINISHED, computerRacerName(number),
                Component.text(RaceTimeFormat.tenths(time)));
    }

    /**
     * A racer's own name, uncoloured so the line it lands in decides how to show it.
     *
     * <p>It exists so that no caller outside this package has to build a text component at all — the
     * one thing that would otherwise force it, a username, is not translatable and so has nowhere
     * else to be made.
     */
    @Contract(pure = true)
    public static Component racerName(String username) {
        return Component.text(username);
    }

    /** What a racer who left before the standings were read out is called. */
    @Contract(pure = true)
    public static Component departed() {
        return Component.translatable(CUP_DEPARTED);
    }

    /**
     * The title a racer is shown when a course reset sends them back: why it happened.
     *
     * @param outOfBounds {@code true} for a racer who left the vertical bounds, {@code false} for a landing
     */
    public static Component resetTitle(boolean outOfBounds) {
        return Component.translatable(outOfBounds ? RESET_TITLE_OUT_OF_BOUNDS : RESET_TITLE_LANDED);
    }

    /**
     * The line under a reset title: where the racer is being sent back to.
     *
     * @param checkpointNumber the one-based number of the checkpoint the racer is returned to, or empty for a reset
     *     to the start
     */
    public static Component resetSubtitle(OptionalInt checkpointNumber) {
        return checkpointNumber.isPresent()
                ? Component.translatable(RESET_TARGET_CHECKPOINT, Component.text(checkpointNumber.getAsInt()))
                : Component.translatable(RESET_TARGET_START);
    }
}
