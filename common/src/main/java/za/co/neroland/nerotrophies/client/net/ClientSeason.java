package za.co.neroland.nerotrophies.client.net;

import java.util.function.Consumer;

import za.co.neroland.nerotrophies.network.SeasonBoardPayload;
import za.co.neroland.nerotrophies.network.SeasonNoticePayload;
import za.co.neroland.nerotrophies.network.SeasonPayload;

/** What the server said about the season: read by boards, walls and the board's screen. Memory only. */
public final class ClientSeason {

    private static volatile SeasonPayload current = SeasonPayload.NONE;
    private static volatile long clockOffset;
    private static volatile int version;
    /** Set by the client start-up: opens or refreshes the screen, and shows a notice. */
    public static volatile Consumer<SeasonBoardPayload> onBoard = p -> { };
    public static volatile Consumer<SeasonNoticePayload> onNotice = p -> { };

    private ClientSeason() {
    }

    public static SeasonPayload current() {
        return current;
    }

    /** Goes up with every change, so that a renderer works its texts out only once. */
    public static int version() {
        return version;
    }

    /** The server's clock. */
    public static long now() {
        return System.currentTimeMillis() + clockOffset;
    }

    static void set(SeasonPayload payload) {
        current = payload;
        clockOffset = payload.now() == 0L ? 0L : payload.now() - System.currentTimeMillis();
        version++;
    }

    static void board(SeasonBoardPayload payload) {
        onBoard.accept(payload);
    }

    static void notice(SeasonNoticePayload payload) {
        onNotice.accept(payload);
    }

    static void clear() {
        set(SeasonPayload.NONE);
    }
}
