package za.co.neroland.nerotrophies.network;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

import za.co.neroland.nerotrophies.registry.TrophyIds;

/**
 * S2C {@code nerotrophies:season}, to everybody: what every Season Board and Record Wall in the world shows. A name is
 * there only for a player who has the hall switch on; anybody else's is empty and shown as "Anonymous".
 *
 * @param number the running season, 0 for none
 * @param nextAt when the next one starts by itself, 0 for never
 * @param now    the server's clock when this was sent
 */
public record SeasonPayload(int number, long startedAt, long endsAt, long nextAt, long now, int players,
        List<Standing> best, List<Hall> hall) implements CustomPacketPayload {

    public static final int MAX_STANDINGS = 50;
    public static final int MAX_HALL = 512;

    /** One line of the standings. */
    public record Standing(int place, String name, int points, boolean you) {

        static void write(FriendlyByteBuf buf, Standing s) {
            buf.writeVarInt(s.place());
            buf.writeUtf(s.name(), PayloadIo.MAX_KEY);
            buf.writeVarInt(s.points());
            buf.writeBoolean(s.you());
        }

        static Standing read(FriendlyByteBuf buf) {
            return new Standing(buf.readVarInt(), buf.readUtf(PayloadIo.MAX_KEY), buf.readVarInt(), buf.readBoolean());
        }
    }

    /** One record of the hall. {@code time}: the value is in ticks. */
    public record Hall(String title, Identifier icon, long value, int season, boolean time, String name, String crew,
            String colour) {

        static void write(FriendlyByteBuf buf, Hall h) {
            buf.writeUtf(h.title(), PayloadIo.MAX_KEY);
            PayloadIo.writeId(buf, h.icon());
            buf.writeVarLong(h.value());
            buf.writeVarInt(h.season());
            buf.writeBoolean(h.time());
            buf.writeUtf(h.name(), PayloadIo.MAX_KEY);
            buf.writeUtf(h.crew(), PayloadIo.MAX_KEY);
            buf.writeUtf(h.colour(), PayloadIo.MAX_KEY);
        }

        static Hall read(FriendlyByteBuf buf) {
            return new Hall(buf.readUtf(PayloadIo.MAX_KEY), PayloadIo.readId(buf), buf.readVarLong(), buf.readVarInt(),
                    buf.readBoolean(), buf.readUtf(PayloadIo.MAX_KEY), buf.readUtf(PayloadIo.MAX_KEY),
                    buf.readUtf(PayloadIo.MAX_KEY));
        }
    }

    public static final SeasonPayload NONE = new SeasonPayload(0, 0L, 0L, 0L, 0L, 0, List.of(), List.of());

    public static final CustomPacketPayload.Type<SeasonPayload> TYPE = TrophyNetwork.type(TrophyIds.PAYLOAD_SEASON);

    public static final StreamCodec<RegistryFriendlyByteBuf, SeasonPayload> CODEC = StreamCodec.of(
            (buf, p) -> {
                buf.writeVarInt(p.number());
                buf.writeLong(p.startedAt());
                buf.writeLong(p.endsAt());
                buf.writeLong(p.nextAt());
                buf.writeLong(p.now());
                buf.writeVarInt(p.players());
                PayloadIo.writeCount(buf, p.best().size(), MAX_STANDINGS);
                p.best().forEach(s -> Standing.write(buf, s));
                PayloadIo.writeCount(buf, p.hall().size(), MAX_HALL);
                p.hall().forEach(h -> Hall.write(buf, h));
            },
            buf -> {
                int number = buf.readVarInt();
                long startedAt = buf.readLong();
                long endsAt = buf.readLong();
                long nextAt = buf.readLong();
                long now = buf.readLong();
                int players = buf.readVarInt();
                int n = PayloadIo.readCount(buf, MAX_STANDINGS);
                List<Standing> best = new ArrayList<>(n);
                for (int i = 0; i < n; i++) {
                    best.add(Standing.read(buf));
                }
                int m = PayloadIo.readCount(buf, MAX_HALL);
                List<Hall> hall = new ArrayList<>(m);
                for (int i = 0; i < m; i++) {
                    hall.add(Hall.read(buf));
                }
                return new SeasonPayload(number, startedAt, endsAt, nextAt, now, players, best, hall);
            });

    public SeasonPayload {
        best = List.copyOf(best);
        hall = List.copyOf(hall);
    }

    @Override
    public CustomPacketPayload.Type<SeasonPayload> type() {
        return TYPE;
    }
}
