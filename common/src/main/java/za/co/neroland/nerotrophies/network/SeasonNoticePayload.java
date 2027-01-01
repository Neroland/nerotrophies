package za.co.neroland.nerotrophies.network;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

import za.co.neroland.nerotrophies.registry.TrophyIds;

/**
 * S2C {@code nerotrophies:season_notice}: a card in Core's notification stack, about the player it goes to or about the
 * season. Never about another player.
 *
 * @param kind   one of the constants: its text is {@code season.nerotrophies.notice.<kind>}
 * @param title  the lang key of the challenge or record meant, or empty
 * @param number the step, points or season number, by kind
 */
public record SeasonNoticePayload(String kind, String title, Identifier icon, int number) implements CustomPacketPayload {

    public static final String STEP = "step";
    public static final String STARTED = "started";
    public static final String ENDED = "ended";
    public static final String MEDAL = "medal";
    public static final String CUP = "cup";
    public static final String RECORD = "record";

    public static final CustomPacketPayload.Type<SeasonNoticePayload> TYPE =
            TrophyNetwork.type(TrophyIds.PAYLOAD_SEASON_NOTICE);

    public static final StreamCodec<RegistryFriendlyByteBuf, SeasonNoticePayload> CODEC = StreamCodec.of(
            (buf, p) -> {
                buf.writeUtf(p.kind(), PayloadIo.MAX_KEY);
                buf.writeUtf(p.title(), PayloadIo.MAX_KEY);
                PayloadIo.writeId(buf, p.icon());
                buf.writeVarInt(p.number());
            },
            buf -> new SeasonNoticePayload(buf.readUtf(PayloadIo.MAX_KEY), buf.readUtf(PayloadIo.MAX_KEY),
                    PayloadIo.readId(buf), buf.readVarInt()));

    @Override
    public CustomPacketPayload.Type<SeasonNoticePayload> type() {
        return TYPE;
    }
}
