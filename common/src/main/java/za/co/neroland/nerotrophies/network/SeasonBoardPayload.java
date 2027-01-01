package za.co.neroland.nerotrophies.network;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

import za.co.neroland.nerotrophies.registry.TrophyIds;
import za.co.neroland.nerotrophies.season.SeasonRules;

/**
 * S2C {@code nerotrophies:season_board}: one player's own view at a Season Board they use. The season itself and the
 * hall come with {@link SeasonPayload}.
 *
 * @param open    opens the screen; otherwise only refreshes an open one
 * @param answer  the lang key of an answer to what the player just did, or empty
 * @param manage  whether the player may start a season
 * @param crewName empty for no crew
 * @param code    the crew's code: only its own members get it
 */
public record SeasonBoardPayload(boolean open, String answer, boolean joined, boolean hall, boolean manage, int points,
        List<Row> rows, String crewName, String crewColour, String code, boolean captain, int crewScore,
        List<SeasonPayload.Standing> members, List<CrewLine> crews, List<SeasonPayload.Standing> standings)
        implements CustomPacketPayload {

    /** One challenge. {@code opensAt} is the server's clock. */
    public record Row(String title, Identifier icon, long opensAt, List<Integer> steps, long done, int daily) {

        static void write(FriendlyByteBuf buf, Row r) {
            buf.writeUtf(r.title(), PayloadIo.MAX_KEY);
            PayloadIo.writeId(buf, r.icon());
            buf.writeLong(r.opensAt());
            PayloadIo.writeCount(buf, r.steps().size(), SeasonRules.STEPS);
            r.steps().forEach(buf::writeVarInt);
            buf.writeVarLong(r.done());
            buf.writeVarInt(r.daily());
        }

        static Row read(FriendlyByteBuf buf) {
            String title = buf.readUtf(PayloadIo.MAX_KEY);
            Identifier icon = PayloadIo.readId(buf);
            long opensAt = buf.readLong();
            int n = PayloadIo.readCount(buf, SeasonRules.STEPS);
            List<Integer> steps = new ArrayList<>(n);
            for (int i = 0; i < n; i++) {
                steps.add(buf.readVarInt());
            }
            return new Row(title, icon, opensAt, steps, buf.readVarLong(), buf.readVarInt());
        }
    }

    /** One crew in the crews' standings. */
    public record CrewLine(String name, String colour, int members, int score, boolean yours) {

        static void write(FriendlyByteBuf buf, CrewLine c) {
            buf.writeUtf(c.name(), PayloadIo.MAX_KEY);
            buf.writeUtf(c.colour(), PayloadIo.MAX_KEY);
            buf.writeVarInt(c.members());
            buf.writeVarInt(c.score());
            buf.writeBoolean(c.yours());
        }

        static CrewLine read(FriendlyByteBuf buf) {
            return new CrewLine(buf.readUtf(PayloadIo.MAX_KEY), buf.readUtf(PayloadIo.MAX_KEY), buf.readVarInt(),
                    buf.readVarInt(), buf.readBoolean());
        }
    }

    public static final CustomPacketPayload.Type<SeasonBoardPayload> TYPE =
            TrophyNetwork.type(TrophyIds.PAYLOAD_SEASON_BOARD);

    public static final StreamCodec<RegistryFriendlyByteBuf, SeasonBoardPayload> CODEC = StreamCodec.of(
            (buf, p) -> {
                buf.writeBoolean(p.open());
                buf.writeUtf(p.answer(), PayloadIo.MAX_KEY);
                buf.writeBoolean(p.joined());
                buf.writeBoolean(p.hall());
                buf.writeBoolean(p.manage());
                buf.writeVarInt(p.points());
                PayloadIo.writeCount(buf, p.rows().size(), SeasonRules.CHALLENGES);
                p.rows().forEach(r -> Row.write(buf, r));
                buf.writeUtf(p.crewName(), PayloadIo.MAX_KEY);
                buf.writeUtf(p.crewColour(), PayloadIo.MAX_KEY);
                buf.writeUtf(p.code(), PayloadIo.MAX_KEY);
                buf.writeBoolean(p.captain());
                buf.writeVarInt(p.crewScore());
                PayloadIo.writeCount(buf, p.members().size(), SeasonRules.CREW_MAX);
                p.members().forEach(s -> SeasonPayload.Standing.write(buf, s));
                PayloadIo.writeCount(buf, p.crews().size(), SeasonPayload.MAX_STANDINGS);
                p.crews().forEach(c -> CrewLine.write(buf, c));
                PayloadIo.writeCount(buf, p.standings().size(), SeasonPayload.MAX_STANDINGS);
                p.standings().forEach(s -> SeasonPayload.Standing.write(buf, s));
            },
            buf -> {
                boolean open = buf.readBoolean();
                String answer = buf.readUtf(PayloadIo.MAX_KEY);
                boolean joined = buf.readBoolean();
                boolean hall = buf.readBoolean();
                boolean manage = buf.readBoolean();
                int points = buf.readVarInt();
                int n = PayloadIo.readCount(buf, SeasonRules.CHALLENGES);
                List<Row> rows = new ArrayList<>(n);
                for (int i = 0; i < n; i++) {
                    rows.add(Row.read(buf));
                }
                String name = buf.readUtf(PayloadIo.MAX_KEY);
                String colour = buf.readUtf(PayloadIo.MAX_KEY);
                String code = buf.readUtf(PayloadIo.MAX_KEY);
                boolean captain = buf.readBoolean();
                int score = buf.readVarInt();
                List<SeasonPayload.Standing> members = standings(buf, SeasonRules.CREW_MAX);
                int c = PayloadIo.readCount(buf, SeasonPayload.MAX_STANDINGS);
                List<CrewLine> crews = new ArrayList<>(c);
                for (int i = 0; i < c; i++) {
                    crews.add(CrewLine.read(buf));
                }
                return new SeasonBoardPayload(open, answer, joined, hall, manage, points, rows, name, colour, code,
                        captain, score, members, crews, standings(buf, SeasonPayload.MAX_STANDINGS));
            });

    private static List<SeasonPayload.Standing> standings(FriendlyByteBuf buf, int max) {
        int n = PayloadIo.readCount(buf, max);
        List<SeasonPayload.Standing> out = new ArrayList<>(n);
        for (int i = 0; i < n; i++) {
            out.add(SeasonPayload.Standing.read(buf));
        }
        return out;
    }

    public SeasonBoardPayload {
        rows = List.copyOf(rows);
        members = List.copyOf(members);
        crews = List.copyOf(crews);
        standings = List.copyOf(standings);
    }

    @Override
    public CustomPacketPayload.Type<SeasonBoardPayload> type() {
        return TYPE;
    }
}
