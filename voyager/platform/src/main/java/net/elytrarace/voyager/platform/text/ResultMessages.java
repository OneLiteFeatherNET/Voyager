package net.elytrarace.voyager.platform.text;

import net.elytrarace.voyager.api.race.MedalTier;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.JoinConfiguration;
import net.kyori.adventure.text.format.TextDecoration;

import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.Contract;

import java.time.Duration;
import java.util.List;
import java.util.Optional;

/**
 * The results of a map and of a cup: places, personal bests, medals and the final standings.
 */
@ApiStatus.Internal
public abstract class ResultMessages {

    private static final String MAP_RESULT_MEDAL = "voyager.result.map.medal";
    private static final String MAP_RESULT_DNF = "voyager.result.map.dnf";
    private static final String MAP_RESULT_SUBTITLE_NEXT = "voyager.result.map.subtitle.next";
    private static final String MAP_RESULT_SUBTITLE_DNF = "voyager.result.map.subtitle.dnf";
    private static final String PLACE_BEHIND = "voyager.result.place.behind";
    private static final String PLACE_AHEAD = "voyager.result.place.ahead";
    private static final String PLACE_ALONE = "voyager.result.place.alone";
    private static final String PB_NEW = "voyager.result.pb.new";
    private static final String PB_FIRST = "voyager.result.pb.first";
    private static final String PB_SLOWER = "voyager.result.pb.slower";
    private static final String PB_EQUAL = "voyager.result.pb.equal";
    private static final String CUP_PLACE_1 = "voyager.cup.place.1.title";
    private static final String CUP_PLACE_2 = "voyager.cup.place.2.title";
    private static final String CUP_PLACE_3 = "voyager.cup.place.3.title";
    private static final String CUP_PLACE_OTHER = "voyager.cup.place.other.title";
    private static final String CUP_PLACE_POINTS = "voyager.cup.place.points";
    private static final String CUP_MAPS = "voyager.result.cup.maps";
    private static final String CUP_HEADING = "voyager.result.cup.heading";
    private static final String CUP_ROW = "voyager.result.cup.row";
    private static final String CUP_NO_TIME = "voyager.result.cup.notime";
    private static final String MEDAL_DIAMOND = "voyager.medal.diamond";
    private static final String MEDAL_GOLD = "voyager.medal.gold";
    private static final String MEDAL_SILVER = "voyager.medal.silver";
    private static final String MEDAL_BRONZE = "voyager.medal.bronze";
    private static final String MEDAL_FINISH = "voyager.medal.finish";
    private static final String MEDAL_DNF = "voyager.medal.dnf";

    private ResultMessages() {
    }

    /** A finisher's map result, in one chat line that is still there when the next map starts. */
    @Contract(pure = true)
    public static Component mapResult(Component mapName, int ringPoints, int medalPoints, MedalTier medal,
            int placementBonus, int total) {
        return Component.translatable(MAP_RESULT_MEDAL,
                mapName,
                Component.text(ringPoints),
                Component.text(medalPoints),
                medal(medal),
                Component.text(placementBonus),
                Component.text(total));
    }

    /** A racer who did not finish, told what they did reach rather than only that they failed. */
    @Contract(pure = true)
    public static Component mapResultDnf(Component mapName, int ringsPassed, int ringCount, int points) {
        return Component.translatable(MAP_RESULT_DNF,
                mapName,
                Component.text(ringsPassed),
                Component.text(ringCount),
                Component.text(points));
    }

    /**
     * The subtitle under a finisher's medal: the next goal, in seconds to save, and the medal it buys.
     *
     * @param saving the time to save for {@code next}, one decimal place with a dot
     * @param next the medal the racer would earn
     */
    @Contract(pure = true)
    public static Component mapResultNextGoal(Duration saving, MedalTier next) {
        return Component.translatable(MAP_RESULT_SUBTITLE_NEXT,
                Component.text(RaceTimeFormat.seconds(saving)),
                medal(next));
    }

    /** The subtitle under a DNF: how many of the rings were reached. No points, which are in chat. */
    @Contract(pure = true)
    public static Component mapResultSubtitleDnf(int ringsPassed, int ringCount) {
        return Component.translatable(MAP_RESULT_SUBTITLE_DNF,
                Component.text(ringsPassed),
                Component.text(ringCount));
    }

    /**
     * A finisher's place, behind the racer directly ahead: the place out of every racer who started, and the gap to that
     * racer.
     *
     * @param place the place, counted from one
     * @param of every racer who started the map
     * @param gap the time between the racer and the one ahead
     * @param rival the name of the racer ahead
     */
    @Contract(pure = true)
    public static Component placeBehind(int place, int of, Duration gap, Component rival) {
        return Component.translatable(PLACE_BEHIND,
                Component.text(place), Component.text(of), Component.text(RaceTimeFormat.seconds(gap)), rival);
    }

    /**
     * A first place, ahead of the racer directly behind: the place out of every racer who started, and the gap to that racer.
     *
     * @param place the place, counted from one
     * @param of every racer who started the map
     * @param gap the time between the racer and the one behind
     * @param rival the name of the racer behind
     */
    @Contract(pure = true)
    public static Component placeAhead(int place, int of, Duration gap, Component rival) {
        return Component.translatable(PLACE_AHEAD,
                Component.text(place), Component.text(of), Component.text(RaceTimeFormat.seconds(gap)), rival);
    }

    /**
     * A place with nobody to measure against: the place out of every racer who started, and no other racer named.
     *
     * @param place the place, counted from one
     * @param of every racer who started the map
     */
    @Contract(pure = true)
    public static Component placeAlone(int place, int of) {
        return Component.translatable(PLACE_ALONE, Component.text(place), Component.text(of));
    }

    /**
     * The personal best clause that ends a place line when the finish beats the stored best.
     *
     * @param delta how much faster than the best the finish was
     */
    @Contract(pure = true)
    public static Component personalBestNew(Duration delta) {
        return Component.translatable(PB_NEW, Component.text(RaceTimeFormat.seconds(delta)));
    }

    /**
     * The personal best clause that ends a place line when the finish is slower than the stored best.
     *
     * @param delta how much slower than the best the finish was
     */
    @Contract(pure = true)
    public static Component personalBestSlower(Duration delta) {
        return Component.translatable(PB_SLOWER, Component.text(RaceTimeFormat.seconds(delta)));
    }

    /** The personal best clause that ends a place line when the finish equals the stored best. */
    @Contract(pure = true)
    public static Component personalBestEqual() {
        return Component.translatable(PB_EQUAL);
    }

    /** The personal best clause that ends a place line on a map that has no stored best yet. */
    @Contract(pure = true)
    public static Component personalBestFirst() {
        return Component.translatable(PB_FIRST);
    }

    /**
     * The title a racer reads for their place when the cup ends: "Victory!" for first, "2nd place" and "3rd place" for the
     * next two, and "Place n" for every other place.
     */
    @Contract(pure = true)
    public static Component placeTitle(int place) {
        return Component.translatable(switch (place) {
            case 1 -> CUP_PLACE_1;
            case 2 -> CUP_PLACE_2;
            case 3 -> CUP_PLACE_3;
            default -> CUP_PLACE_OTHER;
        }, Component.text(place));
    }

    /** The subtitle under a placement title: the points the racer finished the cup with. */
    @Contract(pure = true)
    public static Component placePoints(int points) {
        return Component.translatable(CUP_PLACE_POINTS, Component.text(points));
    }

    /** The heading above the final standings block, with the cup's coloured display name. */
    @Contract(pure = true)
    public static Component cupHeading(Component cupName) {
        return Component.translatable(CUP_HEADING, cupName);
    }

    /** The line under the standings heading that lists the cup's maps in play order, each in its colour. */
    @Contract(pure = true)
    public static Component cupMaps(List<Component> mapNames) {
        return Component.translatable(CUP_MAPS,
                Component.join(JoinConfiguration.separator(Component.text(", ")), mapNames));
    }

    /**
     * One row of the final standings: the place, in the medal colour for the first three, the name, the points, the best
     * time, the maps finished, and the rings passed over the rings of the whole cup.
     *
     * <p>The viewer's own row is bold and carries a marker, and no other row changes.
     *
     * @param name the racer's name, or {@link RaceMessages#departed()} for somebody who has disconnected — a raw
     *     UUID is 36 characters of hexadecimal in the middle of a results table and tells a reader
     *     nothing they can use
     * @param bestTime their fastest map of the cup, absent if they finished none
     * @param viewer   whether this row is the one the reader is shown
     */
    @Contract(pure = true)
    public static Component cupRow(int place, Component name, int points, Optional<Duration> bestTime,
            int mapsFinished, int mapCount, Optional<Integer> ringsPassed, int ringsTotal, boolean viewer) {
        Component placeText = switch (place) {
            case 1 -> Component.text(place, Palette.GOLD);
            case 2 -> Component.text(place, Palette.SILVER);
            case 3 -> Component.text(place, Palette.BRONZE);
            default -> Component.text(place);
        };
        Component row = Component.translatable(CUP_ROW,
                viewer ? Component.text("» ").append(placeText) : placeText,
                name,
                Component.text(points),
                bestTime.map(time -> (Component) Component.text(RaceTimeFormat.tenths(time)))
                        .orElseGet(() -> Component.translatable(CUP_NO_TIME)),
                Component.text(mapsFinished),
                Component.text(mapCount),
                ringsPassed.<Component>map(Component::text).orElseGet(() -> Component.translatable(CUP_NO_TIME)),
                Component.text(ringsTotal));
        return viewer ? row.decorate(TextDecoration.BOLD) : row;
    }

    /** A medal's name, in that medal's colour. */
    @Contract(pure = true)
    public static Component medal(MedalTier tier) {
        return Component.translatable(switch (tier) {
            case DIAMOND -> MEDAL_DIAMOND;
            case GOLD -> MEDAL_GOLD;
            case SILVER -> MEDAL_SILVER;
            case BRONZE -> MEDAL_BRONZE;
            case FINISH -> MEDAL_FINISH;
            case DNF -> MEDAL_DNF;
        });
    }
}
