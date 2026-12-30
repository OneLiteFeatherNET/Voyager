package net.elytrarace.voyager.platform.text;

import net.kyori.adventure.text.format.TextDecoration;
import net.elytrarace.voyager.api.race.MedalTier;
import net.elytrarace.voyager.race.scoring.MedalOutlook;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TranslatableComponent;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;

import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import java.util.OptionalInt;

/**
 * What each message is keyed on and what it carries, checked one call at a time.
 *
 * <p>The wording itself is the bundle's and is rendered end to end by {@code voyager-server}'s
 * {@code MessageBundleTest}. What can go wrong <em>here</em> is an argument in the wrong slot, a
 * number formatted the wrong way, or two different messages sharing a key — all of which produce a
 * line that reads plausibly and says something false.
 */
class MessagesTest {

    private static TranslatableComponent translatable(Component component) {
        assertThat(component).isInstanceOf(TranslatableComponent.class);
        return (TranslatableComponent) component;
    }

    /**
     * Each argument as something a test can name: plain text for a value, {@code @key} for an
     * argument that is itself a translation. Rendering a nested translatable through a serializer
     * here would only prove what the plain-text flattener does with an untranslated key, which is
     * not a fact about this class.
     */
    private static List<String> argumentsOf(Component component) {
        return translatable(component).arguments().stream()
                .map(argument -> (Component) argument.value())
                .map(value -> value instanceof TranslatableComponent nested
                        ? "@" + nested.key()
                        : PlainTextComponentSerializer.plainText().serialize(value))
                .toList();
    }

    // ---------------------------------------------------------------------------------------
    // The flight HUD
    // ---------------------------------------------------------------------------------------

    @Test
    void theFlightHudCarriesTheClockTheCounterTheTotalAndThePad() {
        Component hud = HudMessages.flightHud(Duration.ofMillis(23_400), 12, 35, false);

        assertThat(translatable(hud).key()).isEqualTo("voyager.hud.flight");
        assertThat(argumentsOf(hud)).containsExactly("0:23.4", "12", "35", "      ");
    }

    /**
     * The pad is exactly as wide as the clock, which is what puts the counter on the screen's
     * centreline rather than the gap between the two fields. A pad of a fixed literal width would
     * drift the moment the clock's own width changed.
     */
    @Test
    void thePadIsTheSameWidthAsTheClockItBalances() {
        for (Duration elapsed : List.of(Duration.ZERO, Duration.ofMillis(23_400),
                Duration.ofSeconds(300), Duration.ofSeconds(700))) {
            List<String> arguments = argumentsOf(HudMessages.flightHud(elapsed, 1, 35, false));

            assertThat(arguments.get(3)).hasSameSizeAs(arguments.getFirst());
            assertThat(arguments.get(3)).isBlank();
        }
    }

    /**
     * The flash is a colour change and not a width change. A counter that grew a {@code +10} suffix
     * would shove the clock sideways every 1.7 seconds directly under the crosshair.
     */
    @Test
    void aRingPassRecoloursTheCounterWithoutChangingTheLayout() {
        Component quiet = HudMessages.flightHud(Duration.ofMillis(23_400), 12, 35, false);
        Component flashing = HudMessages.flightHud(Duration.ofMillis(23_400), 12, 35, true);

        assertThat(argumentsOf(flashing)).isEqualTo(argumentsOf(quiet));
        assertThat(counterColour(quiet)).isEqualTo(Palette.VALUE);
        assertThat(counterColour(flashing)).isEqualTo(Palette.OK);
    }

    private static Object counterColour(Component hud) {
        return ((Component) translatable(hud).arguments().get(1).value()).color();
    }

    // ---------------------------------------------------------------------------------------
    // The boss bar
    // ---------------------------------------------------------------------------------------

    @Test
    void theBossBarCarriesTheBandAndTheTimeLeftInIt() {
        MedalOutlook diamond = new MedalOutlook(MedalTier.DIAMOND, Optional.of(Duration.ofMillis(36_600)));

        Component bar = HudMessages.bossBarTitle(1, 3, Component.text("skylift"), diamond.tier(), diamond.untilLost());

        assertThat(translatable(bar).key()).isEqualTo("voyager.hud.bossbar");
        assertThat(argumentsOf(bar)).containsExactly("1", "3", "skylift", "@voyager.hud.medal.left");
    }

    /**
     * The band below every bracket has nothing under it to fall into, so it gets a shorter line
     * rather than a countdown reading zero forever.
     */
    @Test
    void theLastBandHasNoCountdownAtAll() {
        MedalOutlook finish = new MedalOutlook(MedalTier.FINISH, Optional.empty());

        Component bar = HudMessages.bossBarTitle(2, 3, Component.text("skylift"), finish.tier(), finish.untilLost());

        assertThat(translatable(bar).key()).isEqualTo("voyager.hud.bossbar.last");
        assertThat(argumentsOf(bar)).containsExactly("2", "3", "skylift", "@voyager.hud.medal.last");
    }

    // ---------------------------------------------------------------------------------------
    // Start, finish, results
    // ---------------------------------------------------------------------------------------

    @Test
    void theMapBannerCountsMapsAsAPlayerDoes() {
        Component banner = RaceMessages.mapBanner(1, 3, Component.text("skylift"), 35, Duration.ofSeconds(60));

        assertThat(argumentsOf(banner)).containsExactly("1", "3", "skylift", "35", "1:00");
    }

    /**
     * A display name is data: a name written with MiniMessage tags reaches the banner as the literal text, so the
     * tags are shown and never applied.
     */
    @Test
    void aMapNameWithAngleBracketsIsPassedAsPlainTextAndNotParsed() {
        Component banner = RaceMessages.mapBanner(1, 3, Component.text("<rainbow>Blue</rainbow>"), 35, Duration.ofSeconds(60));

        assertThat(argumentsOf(banner)).contains("<rainbow>Blue</rainbow>");
    }

    @Test
    void aFinishCarriesTheCourseAndTheTimeToATenth() {
        Component finished = RaceMessages.finished(Component.text("skylift"), Duration.ofMillis(58_400));

        assertThat(argumentsOf(finished)).containsExactly("skylift", "0:58.4");
    }

    @Test
    void aMedalResultBreaksTheScoreIntoWhatEarnedIt() {
        Component result = ResultMessages.mapResult(Component.text("skylift"), 350, 60, MedalTier.GOLD, 10, 420);

        assertThat(translatable(result).key()).isEqualTo("voyager.result.map.medal");
        assertThat(argumentsOf(result)).containsExactly("skylift", "350", "60", "@voyager.medal.gold", "10", "420");
    }

    /**
     * A DNF is told how far it got, not only that it failed. The ring count is in the line because
     * "23 of 35" is a fact a racer can act on and "DNF" on its own is not.
     */
    @Test
    void aDnfIsToldHowFarItGot() {
        Component result = ResultMessages.mapResultDnf(Component.text("skylift"), 23, 35, 230);

        assertThat(translatable(result).key()).isEqualTo("voyager.result.map.dnf");
        assertThat(argumentsOf(result)).containsExactly("skylift", "23", "35", "230");
    }

    /** The subtitle names the seconds to save and the medal they would earn, with the dot as the separator. */
    @Test
    void theNextGoalNamesTheSecondsToSaveAndTheMedalItBuys() {
        Component goal = ResultMessages.mapResultNextGoal(Duration.ofMillis(800), MedalTier.GOLD);

        assertThat(translatable(goal).key()).isEqualTo("voyager.result.map.subtitle.next");
        assertThat(argumentsOf(goal)).containsExactly("0.8", "@voyager.medal.gold");
    }

    /** A DNF's subtitle is the progress fact alone: the rings reached, and no points. */
    @Test
    void aDnfSubtitleNamesTheRingsReachedAndNoPoints() {
        Component subtitle = ResultMessages.mapResultSubtitleDnf(23, 35);

        assertThat(translatable(subtitle).key()).isEqualTo("voyager.result.map.subtitle.dnf");
        assertThat(argumentsOf(subtitle)).containsExactly("23", "35");
    }

    /** The missed-ring line names the ring by its number, which counts from one. */
    @Test
    void theMissedRingLineNamesTheRingAndIsAWarning() {
        Component missed = RaceMessages.ringMissed(5);

        assertThat(translatable(missed).key()).isEqualTo("voyager.race.ring.missed");
        assertThat(argumentsOf(missed)).containsExactly("5");
    }

    @Test
    void theWinnerIsTitledVictoryAndAFourthPlaceIsTitledWithItsNumber() {
        assertThat(translatable(ResultMessages.placeTitle(1)).key()).isEqualTo("voyager.cup.place.1.title");
        assertThat(translatable(ResultMessages.placeTitle(4)).key()).isEqualTo("voyager.cup.place.other.title");
        assertThat(argumentsOf(ResultMessages.placeTitle(4))).containsExactly("4");
    }

    @Test
    void theViewersOwnStandingsRowIsBoldAndOthersAreNot() {
        Component mine = ResultMessages.cupRow(4, RaceMessages.racerName("Me"), 10, Optional.empty(), 1, 2,
                Optional.of(3), 5, true);
        Component theirs = ResultMessages.cupRow(4, RaceMessages.racerName("Me"), 10, Optional.empty(), 1, 2,
                Optional.of(3), 5, false);

        assertThat(mine.style().decorations().get(TextDecoration.BOLD)).isEqualTo(TextDecoration.State.TRUE);
        assertThat(theirs.style().decorations().get(TextDecoration.BOLD)).isEqualTo(TextDecoration.State.NOT_SET);
    }

    @Test
    void aStandingsRowCarriesThePlaceTheNameThePointsTheMapsAndTheBest() {
        Component row = ResultMessages.cupRow(2, RaceMessages.racerName("Bob"), 380, Optional.of(Duration.ofMillis(56_100)),
                3, 3, Optional.of(58), 70, false);

        assertThat(argumentsOf(row)).containsExactly("2", "Bob", "380", "0:56.1", "3", "3", "58", "70");
    }

    /**
     * A racer who finished nothing has no best time, and the row says so with a dash rather than
     * with a zero — which would read as a run of no length rather than as no run.
     */
    @Test
    void aRacerWithNoFinishedMapGetsAPlaceholderRatherThanAZero() {
        Component row = ResultMessages.cupRow(3, RaceMessages.departed(), 150, Optional.empty(), 0, 3, Optional.empty(), 70, false);

        assertThat(argumentsOf(row))
                .containsExactly("3", "@voyager.result.cup.departed", "150", "@voyager.result.cup.notime", "0", "3",
                        "@voyager.result.cup.notime", "70");
    }

    @Test
    void aDepartedRacerIsNamedRatherThanPrintedAsAUuid() {
        assertThat(translatable(RaceMessages.departed()).key()).isEqualTo("voyager.result.cup.departed");
        assertThat(translatable(RaceMessages.departed()).arguments()).isEmpty();
    }

    @Test
    void everyMedalHasItsOwnKey() {
        Set<String> keys = new HashSet<>();
        for (MedalTier tier : MedalTier.values()) {
            keys.add(translatable(ResultMessages.medal(tier)).key());
        }

        assertThat(keys).hasSize(MedalTier.values().length);
        assertThat(keys).allMatch(key -> key.startsWith("voyager.medal."));
    }

    // ---------------------------------------------------------------------------------------
    // Everything at once
    // ---------------------------------------------------------------------------------------

    /**
     * No two distinct messages share a key. Two would mean one bundle line trying to be two
     * sentences with two different argument lists, which renders as whichever of them was written
     * last plus a missing-argument failure for the other.
     */
    @Test
    void noTwoMessagesShareAKey() {
        List<Component> everyMessage = List.of(
                HudMessages.flightHud(Duration.ZERO, 0, 35, false),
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
                ResultMessages.cupMaps(List.of(Component.text("m"))),
                ResultMessages.cupRow(1, RaceMessages.racerName("n"), 1, Optional.empty(), 1, 1, Optional.empty(), 1, false),
                RaceMessages.departed(),
                CommandMessages.cupRestarted(Component.text("c")),
                CommandMessages.skipTaken(),
                CommandMessages.skipRefused());

        List<String> keys = everyMessage.stream().map(m -> translatable(m).key()).toList();

        assertThat(keys).doesNotHaveDuplicates();
        assertThat(keys).allMatch(key -> key.startsWith("voyager."));
    }

    /**
     * A racer's own name is the one user-facing string that cannot be translated, which is why it
     * has a factory here at all — so that no caller outside this package has to build a component.
     * It carries no colour of its own, so the line it lands in decides.
     */
    @Test
    void aRacerNameIsPlainAndUncolouredSoTheLineDecides() {
        Component name = RaceMessages.racerName("Bob");

        assertThat(PlainTextComponentSerializer.plainText().serialize(name)).isEqualTo("Bob");
        assertThat(name.color()).isNull();
    }

    // ---------------------------------------------------------------------------------------
    // The waiting lobby
    // ---------------------------------------------------------------------------------------

    @Test
    void theActionBarWhileWaitingNamesTheRacersStillNeeded() {
        Component waiting = LobbyMessages.lobbyActionBarWaiting(2);

        assertThat(translatable(waiting).key()).isEqualTo("voyager.lobby.actionbar.waiting.other");
        assertThat(argumentsOf(waiting)).containsExactly("2");
    }

    @Test
    void theActionBarHasTheSingularKeyForOneRacerShort() {
        Component waiting = LobbyMessages.lobbyActionBarWaiting(1);

        assertThat(translatable(waiting).key()).isEqualTo("voyager.lobby.actionbar.waiting.one");
        assertThat(argumentsOf(waiting)).containsExactly("1");
    }

    /**
     * The countdown is shown in whole seconds, rounded up, so 20 s reads 20 and 6 s reads 6. A tick count would
     * read 400 for the same lobby, which is the unit error issue #101 reported.
     */
    @Test
    void countdownShowsWholeSecondsOfTheLobby() {
        assertThat(argumentsOf(LobbyMessages.lobbyActionBarCountdown(Duration.ofSeconds(20)))).containsExactly("20");
        assertThat(argumentsOf(LobbyMessages.lobbyActionBarCountdown(Duration.ofSeconds(6)))).containsExactly("6");
    }

    @Test
    void countdownRoundsAPartialSecondUp() {
        assertThat(argumentsOf(LobbyMessages.lobbyActionBarCountdown(Duration.ofMillis(5_400)))).containsExactly("6");
    }

    @Test
    void cancelledLineNamesOnlineAndNeeded() {
        Component cancelled = LobbyMessages.lobbyCancelled(1, 2);

        assertThat(translatable(cancelled).key()).isEqualTo("voyager.lobby.cancelled");
        assertThat(argumentsOf(cancelled)).containsExactly("1", "2");
    }

    @Test
    void theJoinLineReadsNameCountAndMaximum() {
        Component joined = LobbyMessages.playerJoined("Steve", 4, 16);

        assertThat(translatable(joined).key()).isEqualTo("voyager.lobby.player.join");
        assertThat(argumentsOf(joined)).containsExactly("Steve", "4", "16");
    }

    @Test
    void theSidebarRacersLineNamesOnlineAndMaximum() {
        Component racers = LobbyMessages.lobbySidebarRacers(3, 16);

        assertThat(translatable(racers).key()).isEqualTo("voyager.lobby.sidebar.racers");
        assertThat(argumentsOf(racers)).containsExactly("3", "16");
    }

    @Test
    void theSidebarStatusCountsTheSecondsToTheStart() {
        Component starts = LobbyMessages.lobbySidebarStatusCountdown(Duration.ofSeconds(12));

        assertThat(translatable(starts).key()).isEqualTo("voyager.lobby.sidebar.status.countdown");
        assertThat(argumentsOf(starts)).containsExactly("12");
    }

    @Test
    void theOutOfBoundsResetTitleNamesTheOutOfBoundsReason() {
        assertThat(translatable(RaceMessages.resetTitle(true)).key()).isEqualTo("voyager.reset.title.outofbounds");
    }

    @Test
    void theLandedResetTitleNamesTheLanding() {
        assertThat(translatable(RaceMessages.resetTitle(false)).key()).isEqualTo("voyager.reset.title.landed");
    }

    @Test
    void aCheckpointTargetNamesTheCheckpointByItsOneBasedNumber() {
        TranslatableComponent target = translatable(RaceMessages.resetSubtitle(OptionalInt.of(3)));

        assertThat(target.key()).isEqualTo("voyager.reset.target.checkpoint");
        assertThat(PlainTextComponentSerializer.plainText().serialize(target.arguments().getFirst().asComponent())).isEqualTo("3");
    }

    @Test
    void aResetToTheStartHasItsOwnTargetKey() {
        assertThat(translatable(RaceMessages.resetSubtitle(OptionalInt.empty())).key())
                .isEqualTo("voyager.reset.target.start");
    }

    // ---------------------------------------------------------------------------------------
    // Characterisation of the lines no other test pins
    // ---------------------------------------------------------------------------------------

    @Test
    void aFinishedComputerRacerIsNamedAndTimed() {
        Component line = RaceMessages.computerRacerFinished(2, Duration.ofMillis(23_400));

        assertThat(translatable(line).key()).isEqualTo("voyager.com.racer.finished");
        assertThat(argumentsOf(line)).containsExactly("@voyager.com.racer.name", "0:23.4");
    }

    @Test
    void aComputerRacerIsNamedByItsNumber() {
        Component line = RaceMessages.computerRacerName(2);

        assertThat(translatable(line).key()).isEqualTo("voyager.com.racer.name");
        assertThat(argumentsOf(line)).containsExactly("2");
    }

    @Test
    void theGoSubtitleHasItsOwnKey() {
        Component line = RaceMessages.goJump();

        assertThat(translatable(line).key()).isEqualTo("voyager.race.go.jump");
        assertThat(argumentsOf(line)).isEmpty();
    }

    @Test
    void theMapIntroSubtitleNamesTheAuthors() {
        Component line = RaceMessages.mapIntroSubtitle("Ada, Bo");

        assertThat(translatable(line).key()).isEqualTo("voyager.map.intro.authors");
        assertThat(argumentsOf(line)).containsExactly("Ada, Bo");
    }

    @Test
    void theLeaveItemIsNamed() {
        Component line = LobbyMessages.leaveItemName();

        assertThat(translatable(line).key()).isEqualTo("voyager.lobby.item.leave");
        assertThat(argumentsOf(line)).isEmpty();
    }

    @Test
    void theLeaveItemHasALoreLine() {
        Component line = LobbyMessages.leaveItemLore();

        assertThat(translatable(line).key()).isEqualTo("voyager.lobby.item.leave.lore");
        assertThat(argumentsOf(line)).isEmpty();
    }

    @Test
    void theTutorialItemIsNamed() {
        Component line = LobbyMessages.tutorialItemName();

        assertThat(translatable(line).key()).isEqualTo("voyager.lobby.item.tutorial");
        assertThat(argumentsOf(line)).isEmpty();
    }

    @Test
    void theLeaveRefusalHasItsOwnKey() {
        Component line = LobbyMessages.leaveRefused();

        assertThat(translatable(line).key()).isEqualTo("voyager.lobby.leave.refused");
        assertThat(argumentsOf(line)).isEmpty();
    }

    @Test
    void theBoardSaysHowManyMapsFollow() {
        Component line = LobbyMessages.lobbyBoardMore(3);

        assertThat(translatable(line).key()).isEqualTo("voyager.lobby.board.more");
        assertThat(argumentsOf(line)).containsExactly("3");
    }

    @Test
    void aBoardLineWithoutAuthorsCarriesPlaceAndMap() {
        Component line = LobbyMessages.lobbyBoardMap(1, Component.text("Ridge"), null);

        assertThat(translatable(line).key()).isEqualTo("voyager.lobby.board.map");
        assertThat(argumentsOf(line)).containsExactly("1", "Ridge");
    }

    @Test
    void aBoardLineWithAuthorsCarriesThemLast() {
        Component line = LobbyMessages.lobbyBoardMap(1, Component.text("Ridge"), "Ada");

        assertThat(translatable(line).key()).isEqualTo("voyager.lobby.board.map.authors");
        assertThat(argumentsOf(line)).containsExactly("1", "Ridge", "Ada");
    }

    @Test
    void theHandoffDisconnectHasItsOwnKey() {
        Component line = LobbyMessages.handoffDisconnect();

        assertThat(translatable(line).key()).isEqualTo("voyager.handoff.disconnect");
        assertThat(argumentsOf(line)).isEmpty();
    }

    @Test
    void anEqualPersonalBestHasItsOwnKey() {
        Component line = ResultMessages.personalBestEqual();

        assertThat(translatable(line).key()).isEqualTo("voyager.result.pb.equal");
        assertThat(argumentsOf(line)).isEmpty();
    }

    @Test
    void aFirstPersonalBestHasItsOwnKey() {
        Component line = ResultMessages.personalBestFirst();

        assertThat(translatable(line).key()).isEqualTo("voyager.result.pb.first");
        assertThat(argumentsOf(line)).isEmpty();
    }

    @Test
    void aNewPersonalBestCarriesTheDelta() {
        Component line = ResultMessages.personalBestNew(Duration.ofMillis(1_500));

        assertThat(translatable(line).key()).isEqualTo("voyager.result.pb.new");
        assertThat(argumentsOf(line)).containsExactly("1.5");
    }

    @Test
    void aSlowerFinishCarriesTheDelta() {
        Component line = ResultMessages.personalBestSlower(Duration.ofMillis(1_500));

        assertThat(translatable(line).key()).isEqualTo("voyager.result.pb.slower");
        assertThat(argumentsOf(line)).containsExactly("1.5");
    }

    @Test
    void aPlaceBehindCarriesPlaceFieldGapAndRival() {
        Component line = ResultMessages.placeBehind(2, 5, Duration.ofMillis(1_500), Component.text("Bo"));

        assertThat(translatable(line).key()).isEqualTo("voyager.result.place.behind");
        assertThat(argumentsOf(line)).containsExactly("2", "5", "1.5", "Bo");
    }

    @Test
    void aPlaceAheadCarriesPlaceFieldGapAndRival() {
        Component line = ResultMessages.placeAhead(1, 5, Duration.ofMillis(1_500), Component.text("Bo"));

        assertThat(translatable(line).key()).isEqualTo("voyager.result.place.ahead");
        assertThat(argumentsOf(line)).containsExactly("1", "5", "1.5", "Bo");
    }

    @Test
    void aLonePlaceCarriesPlaceAndField() {
        Component line = ResultMessages.placeAlone(1, 1);

        assertThat(translatable(line).key()).isEqualTo("voyager.result.place.alone");
        assertThat(argumentsOf(line)).containsExactly("1", "1");
    }

    @Test
    void aMissingReloadPermissionHasItsOwnKey() {
        Component line = CommandMessages.reloadDenied();

        assertThat(translatable(line).key()).isEqualTo("voyager.command.reload.denied");
        assertThat(argumentsOf(line)).isEmpty();
    }

    @Test
    void aMissingPermissionHasItsOwnKey() {
        Component line = CommandMessages.commandDenied();

        assertThat(translatable(line).key()).isEqualTo("voyager.command.denied");
        assertThat(argumentsOf(line)).isEmpty();
    }

    @Test
    void aFailedReloadHasItsOwnKey() {
        Component line = CommandMessages.reloadFailed();

        assertThat(translatable(line).key()).isEqualTo("voyager.command.reload.failed");
        assertThat(argumentsOf(line)).isEmpty();
    }

    @Test
    void aPendingReloadHasItsOwnKey() {
        Component line = CommandMessages.reloadPending();

        assertThat(translatable(line).key()).isEqualTo("voyager.command.reload.pending");
        assertThat(argumentsOf(line)).isEmpty();
    }

    @Test
    void aRefusedReloadCarriesTheProblemCount() {
        Component line = CommandMessages.reloadRejected(4);

        assertThat(translatable(line).key()).isEqualTo("voyager.command.reload.rejected");
        assertThat(argumentsOf(line)).containsExactly("4");
    }

    @Test
    void aReloadProblemCarriesItsLine() {
        Component line = CommandMessages.reloadProblem("maps/a.json: broken");

        assertThat(translatable(line).key()).isEqualTo("voyager.command.reload.problem");
        assertThat(argumentsOf(line)).containsExactly("maps/a.json: broken");
    }

    @Test
    void aReloadWarningCarriesItsLine() {
        Component line = CommandMessages.reloadWarning("restart needed");

        assertThat(translatable(line).key()).isEqualTo("voyager.command.reload.warning");
        assertThat(argumentsOf(line)).containsExactly("restart needed");
    }

    @Test
    void theWaitBarCountsDownToTheNextMap() {
        Component line = HudMessages.waitBossBarNext(7);

        assertThat(translatable(line).key()).isEqualTo("voyager.wait.bossbar.next");
        assertThat(argumentsOf(line)).containsExactly("7");
    }

    @Test
    void theWaitBarUsesTheSingularForOneRacer() {
        Component line = HudMessages.waitBossBarWaiting(1);

        assertThat(translatable(line).key()).isEqualTo("voyager.wait.bossbar.waiting.one");
        assertThat(argumentsOf(line)).containsExactly("1");
    }

    @Test
    void theWaitBarUsesThePluralForMoreRacers() {
        Component line = HudMessages.waitBossBarWaiting(2);

        assertThat(translatable(line).key()).isEqualTo("voyager.wait.bossbar.waiting.other");
        assertThat(argumentsOf(line)).containsExactly("2");
    }

    @Test
    void theStandingsSidebarHasATitle() {
        Component line = HudMessages.waitStandingsTitle();

        assertThat(translatable(line).key()).isEqualTo("voyager.wait.sidebar.title");
        assertThat(argumentsOf(line)).isEmpty();
    }

    @Test
    void aStandingsFinisherCarriesPlaceNameTimeAndGap() {
        Component line = HudMessages.waitStandingsFinisher(1, Component.text("Bo"), Duration.ofMillis(23_400), Duration.ZERO);

        assertThat(translatable(line).key()).isEqualTo("voyager.wait.sidebar.finisher");
        assertThat(argumentsOf(line)).containsExactly("1", "Bo", "0:23.4", "@voyager.wait.sidebar.gap");
    }

    @Test
    void aStandingsRacingLineCarriesTheName() {
        Component line = HudMessages.waitStandingsRacing(Component.text("Bo"));

        assertThat(translatable(line).key()).isEqualTo("voyager.wait.sidebar.racing");
        assertThat(argumentsOf(line)).containsExactly("Bo");
    }

    @Test
    void aStandingsDnfLineCarriesTheName() {
        Component line = HudMessages.waitStandingsDnf(Component.text("Bo"));

        assertThat(translatable(line).key()).isEqualTo("voyager.wait.sidebar.dnf");
        assertThat(argumentsOf(line)).containsExactly("Bo");
    }

    @Test
    void theStandingsSidebarSaysHowManyAreNotListed() {
        Component line = HudMessages.waitStandingsMore(3);

        assertThat(translatable(line).key()).isEqualTo("voyager.wait.sidebar.more");
        assertThat(argumentsOf(line)).containsExactly("3");
    }

    @Test
    void theBoardTitleIsTheCupNameItself() {
        Component cup = Component.text("Alpine");

        assertThat(LobbyMessages.lobbyBoardTitle(cup)).isSameAs(cup);
    }

    @Test
    void theHologramShowsTheMapNameItself() {
        Component map = Component.text("Ridge");

        assertThat(LobbyMessages.lobbyHologramName(map)).isSameAs(map);
    }

    @Test
    void theTutorialBackButtonHasItsOwnKey() {
        Component line = TutorialMessages.tutorialBack();

        assertThat(translatable(line).key()).isEqualTo("voyager.tutorial.button.back");
        assertThat(argumentsOf(line)).isEmpty();
    }

    @Test
    void theTutorialNextButtonHasItsOwnKey() {
        Component line = TutorialMessages.tutorialNext();

        assertThat(translatable(line).key()).isEqualTo("voyager.tutorial.button.next");
        assertThat(argumentsOf(line)).isEmpty();
    }

    @Test
    void theTutorialCloseButtonHasItsOwnKey() {
        Component line = TutorialMessages.tutorialClose();

        assertThat(translatable(line).key()).isEqualTo("voyager.tutorial.button.close");
        assertThat(argumentsOf(line)).isEmpty();
    }

    @Test
    void theCupPageTitleNamesTheCup() {
        Component line = TutorialMessages.tutorialCupTitle(Component.text("Alpine"));

        assertThat(translatable(line).key()).isEqualTo("voyager.tutorial.page.6.title");
        assertThat(argumentsOf(line)).containsExactly("Alpine");
    }

    @Test
    void theCupPageBodyJoinsItsLinesWithNewlines() {
        Component line = TutorialMessages.tutorialCupBody(List.of(Component.text("a"), Component.text("b")));

        assertThat(translatable(line).key()).isEqualTo("voyager.tutorial.page.6.body");
        assertThat(argumentsOf(line)).containsExactly("a\nb");
    }

    @Test
    void theCupPageAuthorsLineNamesThem() {
        Component line = TutorialMessages.tutorialCupAuthors("Ada");

        assertThat(translatable(line).key()).isEqualTo("voyager.tutorial.page.6.authors");
        assertThat(argumentsOf(line)).containsExactly("Ada");
    }

    @Test
    void theProfileHeaderNamesThePlayer() {
        Component line = StatsMessages.statsProfileHeader("Ada");

        assertThat(translatable(line).key()).isEqualTo("stats.profile.header");
        assertThat(argumentsOf(line)).containsExactly("Ada");
    }

    @Test
    void theProfileCountsCups() {
        Component line = StatsMessages.statsProfileCups(3);

        assertThat(translatable(line).key()).isEqualTo("stats.profile.cups");
        assertThat(argumentsOf(line)).containsExactly("3");
    }

    @Test
    void theProfileCountsWins() {
        Component line = StatsMessages.statsProfileWins(2);

        assertThat(translatable(line).key()).isEqualTo("stats.profile.wins");
        assertThat(argumentsOf(line)).containsExactly("2");
    }

    @Test
    void theProfileCountsMedalsFromDiamondToBronze() {
        Component line = StatsMessages.statsProfileMedals(1, 2, 3, 4);

        assertThat(translatable(line).key()).isEqualTo("stats.profile.medals");
        assertThat(argumentsOf(line)).containsExactly("1", "2", "3", "4");
    }

    @Test
    void theProfileSplitsFlightTimeIntoHoursMinutesAndSeconds() {
        Component line = StatsMessages.statsProfileFlight(3_723_999);

        assertThat(translatable(line).key()).isEqualTo("stats.profile.flight");
        assertThat(argumentsOf(line)).containsExactly("1", "2", "3");
    }

    @Test
    void anEmptyProfileNamesThePlayer() {
        Component line = StatsMessages.statsProfileNone("Ada");

        assertThat(translatable(line).key()).isEqualTo("stats.profile.none");
        assertThat(argumentsOf(line)).containsExactly("Ada");
    }

    @Test
    void anUnknownPlayerIsNamed() {
        Component line = StatsMessages.statsUnknownPlayer("Ada");

        assertThat(translatable(line).key()).isEqualTo("stats.unknown_player");
        assertThat(argumentsOf(line)).containsExactly("Ada");
    }

    @Test
    void theLeaderboardHeaderNamesTheMap() {
        Component line = StatsMessages.statsLeaderboardHeader(Component.text("Ridge"));

        assertThat(translatable(line).key()).isEqualTo("stats.leaderboard.header");
        assertThat(argumentsOf(line)).containsExactly("Ridge");
    }

    @Test
    void anEmptyLeaderboardNamesTheMap() {
        Component line = StatsMessages.statsLeaderboardEmpty(Component.text("Ridge"));

        assertThat(translatable(line).key()).isEqualTo("stats.leaderboard.empty");
        assertThat(argumentsOf(line)).containsExactly("Ridge");
    }

    @Test
    void anUnknownMapIsNamed() {
        Component line = StatsMessages.statsUnknownMap("ridge");

        assertThat(translatable(line).key()).isEqualTo("stats.unknown_map");
        assertThat(argumentsOf(line)).containsExactly("ridge");
    }

    @Test
    void aServerWithoutStatisticsHasItsOwnKey() {
        Component line = StatsMessages.statsNotRecorded();

        assertThat(translatable(line).key()).isEqualTo("stats.not_recorded");
        assertThat(argumentsOf(line)).isEmpty();
    }

    @Test
    void unavailableStatisticsHaveTheirOwnKey() {
        Component line = StatsMessages.statsUnavailable();

        assertThat(translatable(line).key()).isEqualTo("stats.unavailable");
        assertThat(argumentsOf(line)).isEmpty();
    }

    @Test
    void theStatisticsUsageLineHasItsOwnKey() {
        Component line = StatsMessages.statsUsage();

        assertThat(translatable(line).key()).isEqualTo("stats.usage");
        assertThat(argumentsOf(line)).isEmpty();
    }

    @Test
    void tutorialPage1HasItsOwnTitle() {
        Component line = TutorialMessages.tutorialPageTitle(1);

        assertThat(translatable(line).key()).isEqualTo("voyager.tutorial.page.1.title");
        assertThat(argumentsOf(line)).isEmpty();
    }

    @Test
    void tutorialPage1HasItsOwnBody() {
        Component line = TutorialMessages.tutorialPageBody(1);

        assertThat(translatable(line).key()).isEqualTo("voyager.tutorial.page.1.body");
        assertThat(argumentsOf(line)).isEmpty();
    }

    @Test
    void tutorialPage2HasItsOwnTitle() {
        Component line = TutorialMessages.tutorialPageTitle(2);

        assertThat(translatable(line).key()).isEqualTo("voyager.tutorial.page.2.title");
        assertThat(argumentsOf(line)).isEmpty();
    }

    @Test
    void tutorialPage2HasItsOwnBody() {
        Component line = TutorialMessages.tutorialPageBody(2);

        assertThat(translatable(line).key()).isEqualTo("voyager.tutorial.page.2.body");
        assertThat(argumentsOf(line)).isEmpty();
    }

    @Test
    void tutorialPage3HasItsOwnTitle() {
        Component line = TutorialMessages.tutorialPageTitle(3);

        assertThat(translatable(line).key()).isEqualTo("voyager.tutorial.page.3.title");
        assertThat(argumentsOf(line)).isEmpty();
    }

    @Test
    void tutorialPage3HasItsOwnBody() {
        Component line = TutorialMessages.tutorialPageBody(3);

        assertThat(translatable(line).key()).isEqualTo("voyager.tutorial.page.3.body");
        assertThat(argumentsOf(line)).isEmpty();
    }

    @Test
    void tutorialPage4HasItsOwnTitle() {
        Component line = TutorialMessages.tutorialPageTitle(4);

        assertThat(translatable(line).key()).isEqualTo("voyager.tutorial.page.4.title");
        assertThat(argumentsOf(line)).isEmpty();
    }

    @Test
    void tutorialPage4HasItsOwnBody() {
        Component line = TutorialMessages.tutorialPageBody(4);

        assertThat(translatable(line).key()).isEqualTo("voyager.tutorial.page.4.body");
        assertThat(argumentsOf(line)).isEmpty();
    }

    @Test
    void tutorialPage5HasItsOwnTitle() {
        Component line = TutorialMessages.tutorialPageTitle(5);

        assertThat(translatable(line).key()).isEqualTo("voyager.tutorial.page.5.title");
        assertThat(argumentsOf(line)).isEmpty();
    }

    @Test
    void tutorialPage5HasItsOwnBody() {
        Component line = TutorialMessages.tutorialPageBody(5);

        assertThat(translatable(line).key()).isEqualTo("voyager.tutorial.page.5.body");
        assertThat(argumentsOf(line)).isEmpty();
    }

    @Test
    void aProfileBestCarriesTheMapAndItsTime() {
        Component line = StatsMessages.statsProfileBest(Component.text("Ridge"), 23_456);

        assertThat(translatable(line).key()).isEqualTo("stats.profile.best");
        assertThat(argumentsOf(line)).containsExactly("Ridge", RaceTimeFormat.millis(23_456));
    }

    @Test
    void aLeaderboardEntryCarriesRankNameAndTime() {
        Component line = StatsMessages.statsLeaderboardEntry(1, "Ada", 23_456);

        assertThat(translatable(line).key()).isEqualTo("stats.leaderboard.entry");
        assertThat(argumentsOf(line)).containsExactly("1", "Ada", RaceTimeFormat.millis(23_456));
    }
}
