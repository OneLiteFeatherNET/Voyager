package net.elytrarace.voyager.server;

import net.elytrarace.voyager.api.race.MedalTier;
import net.elytrarace.voyager.platform.text.CommandMessages;
import net.elytrarace.voyager.platform.text.HudMessages;
import net.elytrarace.voyager.platform.text.LobbyMessages;
import net.elytrarace.voyager.platform.text.RaceMessages;
import net.elytrarace.voyager.platform.text.ResultMessages;
import net.elytrarace.voyager.platform.text.StatsMessages;
import net.elytrarace.voyager.platform.text.VoyagerTranslator;
import net.elytrarace.voyager.race.scoring.MedalOutlook;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import net.kyori.adventure.translation.GlobalTranslator;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Properties;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * The shipped bundle, rendered the way a player's client would see it.
 *
 * <h2>Why this is a rendering test and not a key-coverage test</h2>
 *
 * <p>Asserting that a properties file contains a key proves the file contains a key. What a player
 * actually gets is a {@code Component.translatable} rendered through MiniMessage with its arguments
 * bound and the palette applied, and every interesting failure lives in that pipeline rather than in
 * the file: a key nobody added renders as its own dotted name, an argument index one too high throws
 * at render time, a mistyped palette tag survives as visible {@code <c-speeed>} text, and a value
 * written with {@code {0}} prints the braces. So this renders the real calls the server makes,
 * against the real bundle, and reads the sentence back.
 *
 * <p>It is also where the <strong>wording</strong> is pinned. These are the strings a player reads;
 * changing one should be a deliberate edit to a test that says what it used to say.
 */
class MessageBundleTest {

    private static final Pattern PLACEHOLDER = Pattern.compile("<arg:\\d+>");

    /**
     * A fresh translator over the shipped bundle for each test. {@link GlobalTranslator} is process-wide, so the
     * install is undone after every test; no test sees another's source, and the order of tests does not matter.
     */
    private VoyagerTranslator translator;

    @BeforeEach
    void installTheShippedBundle() {
        translator = VoyagerTranslator.fromClasspath(VoyagerTranslator.BUNDLE);
        translator.install();
    }

    @AfterEach
    void removeIt() {
        GlobalTranslator.translator().removeSource(translator);
    }

    private static String render(Component component) {
        return renderIn(component, Locale.US);
    }

    private static String renderIn(Component component, Locale locale) {
        return PlainTextComponentSerializer.plainText()
                .serialize(GlobalTranslator.render(component, locale));
    }

    @Test
    void theBundleIsOnTheClasspathAndHoldsEveryMessage() {
        assertThat(translator.size()).isGreaterThan(20);
    }

    // ---------------------------------------------------------------------------------------
    // In the air
    // ---------------------------------------------------------------------------------------

    /**
     * The clock and the counter are named, and the pad after them is the same width as the clock, so the
     * counter stays on the centreline. The pad is nine spaces: three of gap and six of clock width.
     */
    @Test
    void theFlightHudLabelsTheClockAndTheRingsInEnglish() {
        assertThat(render(HudMessages.flightHud(Duration.ofMillis(23_400), 12, 35, false)))
                .isEqualTo("Time 0:23.4 · Rings 12/35" + " ".repeat(9));
    }

    @Test
    void theFlightHudLabelsTheClockAndTheRingsInGerman() {
        assertThat(renderIn(HudMessages.flightHud(Duration.ofMillis(23_400), 12, 35, false), Locale.GERMANY))
                .isEqualTo("Zeit 0:23.4 · Ringe 12/35" + " ".repeat(9));
    }

    /** The owner's example: the tier, a dot as the decimal, and the words "left" that say what the number is. */
    @Test
    void theBossBarNamesTheTierAndTheSecondsLeftInEnglish() {
        MedalOutlook diamond = new MedalOutlook(MedalTier.DIAMOND, Optional.of(Duration.ofMillis(57_900)));

        assertThat(render(HudMessages.bossBarTitle(1, 2, Component.text("Blue & Red"), diamond.tier(), diamond.untilLost())))
                .isEqualTo("Map 1/2 · Blue & Red · Diamond · 57.9 s left");
    }

    @Test
    void theBossBarNamesTheTierAndTheSecondsLeftInGerman() {
        MedalOutlook diamond = new MedalOutlook(MedalTier.DIAMOND, Optional.of(Duration.ofMillis(57_900)));

        assertThat(renderIn(HudMessages.bossBarTitle(1, 2, Component.text("Blue & Red"), diamond.tier(), diamond.untilLost()), Locale.GERMANY))
                .isEqualTo("Map 1/2 · Blue & Red · Diamant · noch 57.9 s");
    }

    /** Every medal band a German racer can be in is named in German, with no English word or dotted key left. */
    @Test
    void everyBandIsNamedInGermanOnTheBossBar() {
        Map<MedalTier, String> names = Map.of(
                MedalTier.DIAMOND, "Diamant",
                MedalTier.GOLD, "Gold",
                MedalTier.SILVER, "Silber",
                MedalTier.BRONZE, "Bronze");

        names.forEach((tier, german) -> assertThat(renderIn(
                        HudMessages.bossBarTitle(1, 2, Component.text("Blue & Red"),
                                tier, Optional.of(Duration.ofSeconds(30))),
                        Locale.GERMANY))
                .as("the %s band in German", tier)
                .contains(german + " · noch 30.0 s")
                .doesNotContain("voyager."));
    }

    /** The finish band has no countdown, so its line is the tier name alone, in each language. */
    @Test
    void theFinishBandNamesItsTierAloneInEnglish() {
        MedalOutlook finish = new MedalOutlook(MedalTier.FINISH, Optional.empty());

        assertThat(render(HudMessages.bossBarTitle(2, 3, Component.text("skylift"), finish.tier(), finish.untilLost())))
                .isEqualTo("Map 2/3 · skylift · Finish");
    }

    @Test
    void theFinishBandNamesItsTierAloneInGerman() {
        MedalOutlook finish = new MedalOutlook(MedalTier.FINISH, Optional.empty());

        assertThat(renderIn(HudMessages.bossBarTitle(2, 3, Component.text("skylift"), finish.tier(), finish.untilLost()), Locale.GERMANY))
                .isEqualTo("Map 2/3 · skylift · Ziel");
    }

    // ---------------------------------------------------------------------------------------
    // The start
    // ---------------------------------------------------------------------------------------

    @Test
    void theCountdownIsThreeDigitsAndAWord() {
        assertThat(render(RaceMessages.countdownDigit(3))).isEqualTo("3");
        assertThat(render(RaceMessages.countdownDigit(2))).isEqualTo("2");
        assertThat(render(RaceMessages.countdownDigit(1))).isEqualTo("1");
        assertThat(render(RaceMessages.go())).isEqualTo("GO");
    }


    @Test
    void theWaitingActionBarNamesTheRacersStillNeeded() {
        assertThat(render(LobbyMessages.lobbyActionBarWaiting(2)))
                .isEqualTo("Need 2 more players to start");
    }

    @Test
    void theWaitingActionBarHasItsSingularForOneRacer() {
        assertThat(render(LobbyMessages.lobbyActionBarWaiting(1)))
                .isEqualTo("Need 1 more player to start");
    }

    @Test
    void theLobbyCountdownActionBarIsWholeSeconds() {
        assertThat(render(LobbyMessages.lobbyActionBarCountdown(Duration.ofSeconds(20))))
                .isEqualTo("Start in 20 s");
    }

    @Test
    void theCancelledLineSaysWhyAndHowManyAreOnline() {
        assertThat(render(LobbyMessages.lobbyCancelled(1, 2)))
                .isEqualTo("» Start cancelled: 1 of 2 racers online. Waiting for more.");
    }

    @Test
    void theMapBannerCarriesTheBroadcastPrefix() {
        assertThat(render(RaceMessages.mapBanner(1, 3, Component.text("skylift"), 35, Duration.ofSeconds(60))))
                .isEqualTo("» Map 1/3 · skylift — 35 rings · target 1:00");
    }

    // ---------------------------------------------------------------------------------------
    // Results
    // ---------------------------------------------------------------------------------------

    @Test
    void aFinishIsOneSentenceWithTheCourseAndTheTime() {
        assertThat(render(RaceMessages.finished(Component.text("skylift"), Duration.ofMillis(58_400))))
                .isEqualTo("Finished skylift in 0:58.4");
    }

    @Test
    void aMapResultShowsWhereEveryPointCameFrom() {
        assertThat(render(ResultMessages.mapResult(Component.text("skylift"), 350, 60, MedalTier.DIAMOND, 10, 420)))
                .isEqualTo("skylift — 350 from rings · 60 for DIAMOND · 10 for placement = 420");
    }

    @Test
    void aDnfIsToldHowFarItGotRatherThanOnlyThatItFailed() {
        assertThat(render(ResultMessages.mapResultDnf(Component.text("skylift"), 23, 35, 230)))
                .isEqualTo("skylift — DNF. 23 of 35 rings, 230 points.");
    }

    @Test
    void theResultTitleIsOneWordAndOneLine() {
        assertThat(render(ResultMessages.medal(MedalTier.GOLD))).isEqualTo("GOLD");
        assertThat(render(ResultMessages.mapResultNextGoal(Duration.ofMillis(800), MedalTier.GOLD)))
                .isEqualTo("0.8 s faster for GOLD");
        assertThat(render(ResultMessages.mapResultSubtitleDnf(23, 35)))
                .isEqualTo("23 of 35 rings");
    }

    @Test
    void everyMedalHasAWordOfItsOwn() {
        assertThat(MedalTier.values()).allSatisfy(tier ->
                assertThat(render(ResultMessages.medal(tier))).isEqualToIgnoringCase(tier.name()));
    }

    /** The finish medal word is in sentence case, not capitals, so a line reads as a sentence. */
    @Test
    void theFinishMedalWordIsInSentenceCase() {
        assertThat(render(ResultMessages.medal(MedalTier.FINISH))).isEqualTo("Finish");
    }

    @Test
    void theCupEndsWithATitleAndAStandingsBlock() {
        assertThat(render(ResultMessages.placeTitle(1))).isEqualTo("Victory!");
        assertThat(render(ResultMessages.placePoints(420))).isEqualTo("420 points");
        assertThat(render(ResultMessages.cupHeading(Component.text("test_cup")))).isEqualTo("» test_cup — final standings");
    }

    /**
     * A display name is a proper noun and is never translated: the German bar and the English bar name the cup the
     * same way.
     */
    @Test
    void aDisplayNameReadsTheSameInGermanAsInEnglish() {
        Component line = LobbyMessages.lobbyBoardMap(1, Component.text("Testing Cup"), null);

        assertThat(renderIn(line, Locale.US)).contains("Testing Cup");
        assertThat(renderIn(line, Locale.GERMANY)).contains("Testing Cup");
    }

    @Test
    void aStandingsRowReadsAsATable() {
        Component row = ResultMessages.cupRow(2, RaceMessages.racerName("Bob"), 380,
                Optional.of(Duration.ofMillis(56_100)), 3, 3, Optional.of(58), 70, false);

        assertThat(render(row)).isEqualTo("  2  Bob  ·  380 points  ·  best 0:56.1  ·  3/3 maps  ·  58/70 rings");
    }

    /**
     * A racer who left before the standings were read out, and one who finished nothing. Between
     * them these two placeholders are the difference between a readable table and a line of
     * hexadecimal next to a zero that looks like a time.
     */
    @Test
    void aDepartedRacerWithNoFinishedMapIsStillAReadableRow() {
        Component row = ResultMessages.cupRow(3, RaceMessages.departed(), 150, Optional.empty(), 0, 3, Optional.empty(), 70, false);

        assertThat(render(row)).isEqualTo("  3  (left)  ·  150 points  ·  best —  ·  0/3 maps  ·  —/70 rings");
    }

    // ---------------------------------------------------------------------------------------
    // Everything else a player or an operator is told
    // ---------------------------------------------------------------------------------------

    @Test
    void aPlayerWhoJoinsIntoARunningCupIsToldWhatIsHappening() {
        assertThat(render(RaceMessages.joinedMidCup()))
                .isEqualTo("» A cup is running. You join at the next map.");
    }

    @Test
    void theOperatorCommandsAnswerInWords() {
        assertThat(render(CommandMessages.cupRestarted(Component.text("test_cup"))))
                .isEqualTo("Cup test_cup restarted, lobby skipped");
        assertThat(render(CommandMessages.skipTaken())).isEqualTo("Ending the current map on the next tick");
        assertThat(render(CommandMessages.skipRefused()))
                .isEqualTo("Nothing is racing — a skip is not banked for the next map");
    }

    /**
     * Nothing renders as its own key, and nothing leaks a tag. Both are what a missing key and a
     * mistyped palette tag look like, and both would otherwise ship — a translation that failed to
     * translate is not an exception, it is a sentence that reads like a stack trace.
     */
    @Test
    void noMessageRendersAsARawKeyOrLeavesATagBehind() {
        List<Component> everyMessage = List.of(
                HudMessages.flightHud(Duration.ZERO, 0, 35, false),
                HudMessages.flightHud(Duration.ZERO, 1, 35, true),
                HudMessages.bossBarTitle(1, 1, Component.text("m"), MedalTier.GOLD, Optional.of(Duration.ZERO)),
                HudMessages.bossBarTitle(1, 1, Component.text("m"), MedalTier.FINISH, Optional.empty()),
                RaceMessages.countdownDigit(3),
                RaceMessages.go(),
                RaceMessages.mapBanner(1, 1, Component.text("m"), 1, Duration.ofSeconds(1)),
                RaceMessages.finished(Component.text("m"), Duration.ZERO),
                RaceMessages.joinedMidCup(),
                ResultMessages.mapResult(Component.text("m"), 1, 2, MedalTier.GOLD, 3, 6),
                ResultMessages.mapResultDnf(Component.text("m"), 1, 2, 3),
                ResultMessages.mapResultNextGoal(Duration.ZERO, MedalTier.GOLD),
                ResultMessages.mapResultSubtitleDnf(1, 2),
                RaceMessages.ringMissed(1),
                LobbyMessages.playersJoined(2, 3, 4),
                ResultMessages.placeTitle(1),
                ResultMessages.placePoints(2),
                ResultMessages.cupHeading(Component.text("c")),
                ResultMessages.cupRow(1, RaceMessages.racerName("n"), 1, Optional.empty(), 1, 1, Optional.empty(), 1, false),
                RaceMessages.departed(),
                ResultMessages.medal(MedalTier.DIAMOND),
                ResultMessages.medal(MedalTier.DNF),
                CommandMessages.cupRestarted(Component.text("c")),
                CommandMessages.skipTaken(),
                CommandMessages.skipRefused(),
                StatsMessages.statsProfileHeader("Alex"),
                StatsMessages.statsProfileCups(2),
                StatsMessages.statsProfileWins(1),
                StatsMessages.statsProfileMedals(1, 0, 0, 2),
                StatsMessages.statsProfileFlight(90_000L),
                StatsMessages.statsProfileBest(Component.text("ridge"), 61_200L),
                StatsMessages.statsProfileNone("Alex"),
                StatsMessages.statsUnknownPlayer("Nobody"),
                StatsMessages.statsLeaderboardHeader(Component.text("ridge")),
                StatsMessages.statsLeaderboardEntry(1, "Alex", 61_200L),
                StatsMessages.statsLeaderboardEmpty(Component.text("ridge")),
                StatsMessages.statsUnknownMap("nowhere"),
                StatsMessages.statsNotRecorded(),
                StatsMessages.statsUnavailable(),
                StatsMessages.statsUsage());

        for (Component message : everyMessage) {
            String rendered = render(message);

            assertThat(rendered).as("rendered text").isNotBlank();
            assertThat(rendered).as("a key that resolved to nothing").doesNotContain("voyager.");
            assertThat(rendered).as("an unresolved MiniMessage tag").doesNotContain("<");
            assertThat(rendered).as("a MessageFormat placeholder").doesNotContain("{0}");
        }
    }


    // ---------------------------------------------------------------------------------------
    // Statistics
    // ---------------------------------------------------------------------------------------

    @Test
    void theLeaderboardLineShowsRankNameAndTheTimeWithThreeDecimals() {
        assertThat(render(StatsMessages.statsLeaderboardEntry(1, "Alex", 61_200L)))
                .isEqualTo("1. Alex \u00b7 61.200 s");
    }

    @Test
    void theFlightLineSplitsTheGlidingTimeIntoHoursMinutesAndSeconds() {
        assertThat(render(StatsMessages.statsProfileFlight(3_723_400L)))
                .isEqualTo("Flight time: 1 h 2 min 3 s");
    }

    @Test
    void everyStatisticsKeyHasTheSamePlaceholdersInBothLocales() throws IOException {
        Properties english = bundle("/voyager_en_US.properties");
        Properties german = bundle("/voyager_de_DE.properties");
        List<String> keys = english.stringPropertyNames().stream()
                .filter(key -> key.startsWith("stats."))
                .sorted()
                .toList();

        assertThat(keys).as("the statistics keys, one line each").hasSize(15);
        assertThat(german.stringPropertyNames().stream().filter(key -> key.startsWith("stats.")).sorted().toList())
                .as("the German bundle names the same statistics keys")
                .isEqualTo(keys);
        for (String key : keys) {
            assertThat(placeholders(german.getProperty(key)))
                    .as("the placeholders of %s in de_DE", key)
                    .isEqualTo(placeholders(english.getProperty(key)));
        }
    }

    private static Properties bundle(String resource) throws IOException {
        Properties properties = new Properties();
        try (InputStream stream = MessageBundleTest.class.getResourceAsStream(resource)) {
            assertThat(stream).as("the bundle %s is on the classpath", resource).isNotNull();
            properties.load(new InputStreamReader(stream, StandardCharsets.UTF_8));
        }
        return properties;
    }

    /** The {@code <arg:N>} placeholders of one line, in the order they appear. */
    private static List<String> placeholders(String line) {
        List<String> found = new ArrayList<>();
        Matcher matcher = PLACEHOLDER.matcher(line);
        while (matcher.find()) {
            found.add(matcher.group());
        }
        return found;
    }
}

