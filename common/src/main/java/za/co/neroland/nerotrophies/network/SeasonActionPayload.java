package za.co.neroland.nerotrophies.network;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

import za.co.neroland.nerotrophies.registry.TrophyIds;

/**
 * C2S {@code nerotrophies:season_action}: a button on the Season Board's screen. The server checks every one against the
 * board the sender used last, which they must still stand at.
 *
 * @param first  a crew name or a crew code
 * @param second a crew colour
 * @param index  a crew member's place
 */
public record SeasonActionPayload(Action action, String first, String second, int index) implements CustomPacketPayload {

    private static final int MAX_TEXT = 32;

    /** Sent by order: append only. */
    public enum Action {
        REFRESH, CLOSE, JOIN, LEAVE, HALL_ON, HALL_OFF, CREATE_CREW, JOIN_CREW, LEAVE_CREW, REMOVE_MEMBER, START;

        static Action of(int i) {
            return i >= 0 && i < values().length ? values()[i] : REFRESH;
        }
    }

    public static final CustomPacketPayload.Type<SeasonActionPayload> TYPE =
            TrophyNetwork.type(TrophyIds.PAYLOAD_SEASON_ACTION);

    public static final StreamCodec<RegistryFriendlyByteBuf, SeasonActionPayload> CODEC = StreamCodec.of(
            (buf, p) -> {
                buf.writeByte(p.action().ordinal());
                buf.writeUtf(p.first(), MAX_TEXT);
                buf.writeUtf(p.second(), MAX_TEXT);
                buf.writeVarInt(p.index());
            },
            buf -> new SeasonActionPayload(Action.of(buf.readByte()), buf.readUtf(MAX_TEXT), buf.readUtf(MAX_TEXT),
                    buf.readVarInt()));

    public static SeasonActionPayload of(Action action) {
        return new SeasonActionPayload(action, "", "", 0);
    }

    @Override
    public CustomPacketPayload.Type<SeasonActionPayload> type() {
        return TYPE;
    }
}
