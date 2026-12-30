package net.elytrarace.voyager.platform.text;

import net.elytrarace.voyager.api.race.MedalTier;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextColor;

import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.Contract;

import java.time.Duration;
import java.util.Optional;

/**
 * The lines of the flight HUD, the boss bar and the standings a waiting racer reads.
 */
@ApiStatus.Internal
public abstract class HudMessages {

    private static final String FLIGHT_HUD = "voyager.hud.flight";
    private static final String BOSS_BAR = "voyager.hud.bossbar";
    private static final String BOSS_BAR_LAST_BAND = "voyager.hud.bossbar.last";
    private static final String BOSS_BAR_MEDAL_LEFT = "voyager.hud.medal.left";
    private static final String BOSS_BAR_MEDAL_LAST = "voyager.hud.medal.last";
    private static final String TIER_DIAMOND = "voyager.hud.tier.diamond";
    private static final String TIER_GOLD = "voyager.hud.tier.gold";
    private static final String TIER_SILVER = "voyager.hud.tier.silver";
    private static final String TIER_BRONZE = "voyager.hud.tier.bronze";
    private static final String TIER_FINISH = "voyager.hud.tier.finish";
    private static final String TIER_DNF = "voyager.hud.tier.dnf";
    private static final String WAIT_BOSS_BAR_NEXT = "voyager.wait.bossbar.next";
    private static final String WAIT_BOSS_BAR_WAITING = "voyager.wait.bossbar.waiting.other";
    private static final String WAIT_BOSS_BAR_WAITING_ONE = "voyager.wait.bossbar.waiting.one";
    private static final String WAIT_SIDEBAR_TITLE = "voyager.wait.sidebar.title";
    private static final String WAIT_SIDEBAR_FINISHER = "voyager.wait.sidebar.finisher";
    private static final String WAIT_SIDEBAR_GAP = "voyager.wait.sidebar.gap";
    private static final String WAIT_SIDEBAR_RACING = "voyager.wait.sidebar.racing";
    private static final String WAIT_SIDEBAR_DNF = "voyager.wait.sidebar.dnf";
    private static final String WAIT_SIDEBAR_MORE = "voyager.wait.sidebar.more";

    private HudMessages() {
    }

    /**
     * The flight HUD: the race clock and the ring counter, and nothing else.
     *
     * <p>Two fields, not three. A boost bar was designed for the third slot and cut: it duplicates
     * the vanilla item-cooldown sweep the client already draws in the same band of the screen, and at
     * a 30-tick burn against a 40-tick cooldown it would animate a state the racer has no alternative
     * to for three quarters of every cycle.
     *
     * <p>The third argument is a run of spaces as wide as the clock. Adventure centres the whole
     * action-bar string, so with two visible fields it is the gap between them that lands on the
     * screen's centreline; the counter is the field a racer actually checks, so it is padded onto the
     * centreline instead. Minecraft's font is not monospace, so this is close rather than exact —
     * exact needs a resource pack — but it is <em>stable</em>: the pad is the same width every tick,
     * so the HUD never twitches, and a field set that shifts sideways every 1.7 seconds under the
     * crosshair is worse than the information it carries.
     *
     * @param justPassed whether the racer passed a ring in the last few ticks, which turns the
     *     counter green without changing its width
     */
    @Contract(pure = true)
    public static Component flightHud(Duration elapsed, int ringsPassed, int ringCount, boolean justPassed) {
        String clock = RaceTimeFormat.tenths(elapsed);
        TextColor counterColour = justPassed ? Palette.OK : Palette.VALUE;
        return Component.translatable(FLIGHT_HUD,
                Component.text(clock),
                Component.text(ringsPassed, counterColour),
                Component.text(ringCount),
                Component.text(" ".repeat(clock.length())));
    }

    /**
     * The boss bar's title: which map, which map name, and the best medal still reachable together
     * with how long is left to keep it.
     *
     * <p>The medal is named in words, and the name and the time left are one phrase, coloured with
     * the medal's own colour. The phrase is what tells a racer which band they are in, so the bar
     * itself carries no colour of the medal (see {@link Palette#BOSS_BAR_COLOUR}).
     *
     * <p>{@link MedalTier#FINISH} has no countdown, because there is no band under it to fall into,
     * so it gets the name alone rather than a zero.
     */
    @Contract(pure = true)
    public static Component bossBarTitle(int mapNumber, int mapCount, Component mapName, MedalTier medal,
            Optional<Duration> untilLost) {
        TextColor colour = Palette.of(medal);
        Component tier = Component.translatable(tierKey(medal));
        return untilLost
                .map(left -> Component.translatable(BOSS_BAR,
                        Component.text(mapNumber),
                        Component.text(mapCount),
                        mapName,
                        Component.translatable(BOSS_BAR_MEDAL_LEFT, tier,
                                Component.text(RaceTimeFormat.seconds(left))).color(colour)))
                .orElseGet(() -> Component.translatable(BOSS_BAR_LAST_BAND,
                        Component.text(mapNumber),
                        Component.text(mapCount),
                        mapName,
                        Component.translatable(BOSS_BAR_MEDAL_LAST, tier).color(colour)));
    }

    /** The key of a medal band's name as the boss bar writes it: words, not the capitals the results use. */
    private static String tierKey(MedalTier tier) {
        return switch (tier) {
            case DIAMOND -> TIER_DIAMOND;
            case GOLD -> TIER_GOLD;
            case SILVER -> TIER_SILVER;
            case BRONZE -> TIER_BRONZE;
            case FINISH -> TIER_FINISH;
            case DNF -> TIER_DNF;
        };
    }

    /**
     * The boss bar's title while a racer waits for the next map: the whole seconds left until its GO, rounded up.
     *
     * @param secondsLeft the seconds left
     */
    @Contract(pure = true)
    public static Component waitBossBarNext(long secondsLeft) {
        return Component.translatable(WAIT_BOSS_BAR_NEXT, Component.text(secondsLeft));
    }

    /**
     * The boss bar's title while a racer already stands in the next map and some racers still race the one before it.
     *
     * @param racers how many racers are still on the previous map
     */
    @Contract(pure = true)
    public static Component waitBossBarWaiting(int racers) {
        return Component.translatable(racers == 1 ? WAIT_BOSS_BAR_WAITING_ONE : WAIT_BOSS_BAR_WAITING,
                Component.text(racers));
    }

    /** The title of the standings sidebar that is shown while a racer waits. */
    @Contract(pure = true)
    public static Component waitStandingsTitle() {
        return Component.translatable(WAIT_SIDEBAR_TITLE);
    }

    /**
     * A finisher's line on the standings sidebar: the place, the name, the time on the map and the gap to the leader.
     *
     * @param place the place, counted from one
     * @param name the racer's name
     * @param time the time the racer finished the map in
     * @param behindLeader the gap to the leader, zero for the leader
     */
    @Contract(pure = true)
    public static Component waitStandingsFinisher(int place, Component name, Duration time, Duration behindLeader) {
        return Component.translatable(WAIT_SIDEBAR_FINISHER,
                Component.text(place), name, Component.text(RaceTimeFormat.tenths(time)),
                Component.translatable(WAIT_SIDEBAR_GAP, Component.text(RaceTimeFormat.seconds(behindLeader))));
    }

    /** A racer still racing the map, on the standings sidebar. */
    @Contract(pure = true)
    public static Component waitStandingsRacing(Component name) {
        return Component.translatable(WAIT_SIDEBAR_RACING, name);
    }

    /** A racer who did not finish the map, on the standings sidebar. */
    @Contract(pure = true)
    public static Component waitStandingsDnf(Component name) {
        return Component.translatable(WAIT_SIDEBAR_DNF, name);
    }

    /**
     * The last line of a standings sidebar that has more racers than lines.
     *
     * @param more how many racers are not listed
     */
    @Contract(pure = true)
    public static Component waitStandingsMore(int more) {
        return Component.translatable(WAIT_SIDEBAR_MORE, Component.text(more));
    }
}
