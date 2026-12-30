package net.elytrarace.voyager.platform.text;

import net.kyori.adventure.text.Component;

import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.Nullable;

import java.time.Duration;

/**
 * The lines of the lobby: joins, the action bar, the sidebar, the cup board, the hotbar items and the handoff.
 */
@ApiStatus.Internal
public abstract class LobbyMessages {

    private static final String LOBBY_ACTIONBAR_WAITING = "voyager.lobby.actionbar.waiting.other";
    private static final String LOBBY_ACTIONBAR_WAITING_ONE = "voyager.lobby.actionbar.waiting.one";
    private static final String LOBBY_ACTIONBAR_COUNTDOWN = "voyager.lobby.actionbar.countdown";
    private static final String LOBBY_SIDEBAR_RACERS = "voyager.lobby.sidebar.racers";
    private static final String LOBBY_SIDEBAR_WAITING = "voyager.lobby.sidebar.status.waiting";
    private static final String LOBBY_SIDEBAR_STARTS = "voyager.lobby.sidebar.status.countdown";
    private static final String LOBBY_LEAVE_REFUSED = "voyager.lobby.leave.refused";
    private static final String LOBBY_ITEM_LEAVE = "voyager.lobby.item.leave";
    private static final String LOBBY_ITEM_LEAVE_LORE = "voyager.lobby.item.leave.lore";
    private static final String LOBBY_ITEM_TUTORIAL = "voyager.lobby.item.tutorial";
    private static final String LOBBY_CANCELLED = "voyager.lobby.cancelled";
    private static final String LOBBY_PLAYER_JOIN = "voyager.lobby.player.join";
    private static final String LOBBY_PLAYERS_JOINED = "voyager.lobby.player.joined.many";
    private static final String HANDOFF_DISCONNECT = "voyager.handoff.disconnect";
    private static final String LOBBY_BOARD_MAP = "voyager.lobby.board.map";
    private static final String LOBBY_BOARD_MORE = "voyager.lobby.board.more";
    private static final long MILLIS_PER_SECOND = 1_000L;
    private static final String LOBBY_BOARD_MAP_AUTHORS = "voyager.lobby.board.map.authors";

    private LobbyMessages() {
    }

    /**
     * Sent to every online racer when a racer joins: who joined, how many are online now, and the maximum.
     *
     * <p>The maximum is soft (ADR-0029): a join past it is announced with the count above the maximum, not refused.
     */
    @Contract(pure = true)
    public static Component playerJoined(String name, int online, int maximum) {
        return Component.translatable(LOBBY_PLAYER_JOIN,
                Component.text(name), Component.text(online), Component.text(maximum));
    }

    /**
     * Sent to every online racer for a burst of joins told as one line: how many joined in the window, and how many
     * are online now against the maximum. Used for two or more joins; a single join keeps {@link #playerJoined}.
     *
     * @param joined how many racers joined in the window, two or more
     */
    @Contract(pure = true)
    public static Component playersJoined(int joined, int online, int maximum) {
        return Component.translatable(LOBBY_PLAYERS_JOINED,
                Component.text(joined), Component.text(online), Component.text(maximum));
    }

    /**
     * The action bar of a waiting racer while the minimum is not met: how many racers are still needed to start. One
     * racer short has its own key, so the line reads "Need 1 more player", not "Need 1 more players".
     *
     * @param needed how many racers the cup still needs, at least one
     */
    @Contract(pure = true)
    public static Component lobbyActionBarWaiting(int needed) {
        return Component.translatable(needed == 1 ? LOBBY_ACTIONBAR_WAITING_ONE : LOBBY_ACTIONBAR_WAITING,
                Component.text(needed));
    }

    /**
     * The action bar during the start countdown: the time left in whole seconds, rounded up, so the figure is never zero
     * while the launch is still ahead.
     */
    @Contract(pure = true)
    public static Component lobbyActionBarCountdown(Duration remaining) {
        return Component.translatable(LOBBY_ACTIONBAR_COUNTDOWN, Component.text(wholeSecondsUp(remaining)));
    }

    /**
     * The racers line of the lobby sidebar: how many racers are online, out of the maximum.
     *
     * @param online  how many racers are online
     * @param maximum how many racers make a full server
     */
    @Contract(pure = true)
    public static Component lobbySidebarRacers(int online, int maximum) {
        return Component.translatable(LOBBY_SIDEBAR_RACERS, Component.text(online), Component.text(maximum));
    }

    /** The status line of the lobby sidebar while the minimum is not met. */
    @Contract(pure = true)
    public static Component lobbySidebarStatusWaiting() {
        return Component.translatable(LOBBY_SIDEBAR_WAITING);
    }

    /** The status line of the lobby sidebar during the start countdown: the whole seconds left, rounded up. */
    @Contract(pure = true)
    public static Component lobbySidebarStatusCountdown(Duration remaining) {
        return Component.translatable(LOBBY_SIDEBAR_STARTS, Component.text(wholeSecondsUp(remaining)));
    }

    /** The last line of the lobby sidebar. */
    /** Told to the racers still online when a countdown is cancelled for want of racers. */
    @Contract(pure = true)
    public static Component lobbyCancelled(int online, int needed) {
        return Component.translatable(LOBBY_CANCELLED, Component.text(online), Component.text(needed));
    }

    /**
     * The title of the lobby's cup board: the cup's name. The name is the cup's own, not a sentence the game wrote.
     *
     * @param cup the cup's coloured display name
     */
    @Contract(pure = true)
    public static Component lobbyBoardTitle(Component cup) {
        return cup;
    }

    /**
     * One map line of the lobby's cup board: its place in the cup, its coloured display name and, when they fit on the
     * line, its authors. The name is the map's own, so it is not translated; the place, the layout and "by" are.
     *
     * @param position the map's place in play order, from one
     * @param map      the map's coloured display name
     * @param authors  the authors as one line of text, or {@code null} when the line has none
     */
    @Contract(pure = true)
    public static Component lobbyBoardMap(int position, Component map, @Nullable String authors) {
        if (authors == null) {
            return Component.translatable(LOBBY_BOARD_MAP, Component.text(position), map);
        }
        return Component.translatable(LOBBY_BOARD_MAP_AUTHORS, Component.text(position), map, Component.text(authors));
    }

    /**
     * The last line of the lobby's cup board when the cup has more maps than the board holds: how many follow.
     *
     * @param more how many maps the board does not list
     */
    @Contract(pure = true)
    public static Component lobbyBoardMore(int more) {
        return Component.translatable(LOBBY_BOARD_MORE, Component.text(more));
    }

    /**
     * One map name on the hologram. The hologram is one shared entity, so it carries no translated line: a map's name is
     * the only text it shows, and that is not a sentence the game wrote.
     *
     * @param map the map's display name
     */
    @Contract(pure = true)
    public static Component lobbyHologramName(Component map) {
        return map;
    }

    /** The name of the leave item, the dark oak door in the lobby's hotbar. */
    @Contract(pure = true)
    public static Component leaveItemName() {
        return Component.translatable(LOBBY_ITEM_LEAVE);
    }

    /** The lore line of the leave item: where it sends the racer. */
    @Contract(pure = true)
    public static Component leaveItemLore() {
        return Component.translatable(LOBBY_ITEM_LEAVE_LORE);
    }

    /** The name of the tutorial book in the lobby's hotbar. */
    @Contract(pure = true)
    public static Component tutorialItemName() {
        return Component.translatable(LOBBY_ITEM_TUTORIAL);
    }

    /** Told to a racer who asks to leave while the racer is not waiting in the lobby. */
    @Contract(pure = true)
    public static Component leaveRefused() {
        return Component.translatable(LOBBY_LEAVE_REFUSED);
    }

    /** The time left in whole seconds, rounded up and never negative. */
    private static long wholeSecondsUp(Duration remaining) {
        long millis = Math.max(0L, remaining.toMillis());
        return (millis + MILLIS_PER_SECOND - 1) / MILLIS_PER_SECOND;
    }

    /**
     * The disconnect a racer gets when no hub handoff runs (a local run without the bridge) or the handoff refuses. The
     * refusal is not retried; the racer reconnects (ADR-0033).
     */
    @Contract(pure = true)
    public static Component handoffDisconnect() {
        return Component.translatable(HANDOFF_DISCONNECT);
    }
}
