package za.co.neroland.nerotrophies.client.render;

import java.util.List;

import com.mojang.blaze3d.vertex.PoseStack;

import net.minecraft.network.chat.Component;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

import za.co.neroland.nerotrophies.block.DisplayProps;
import za.co.neroland.nerotrophies.block.RecordWallBlock;
import za.co.neroland.nerotrophies.blockentity.SeasonPanelBlockEntity;
import za.co.neroland.nerotrophies.client.net.ClientSeason;
import za.co.neroland.nerotrophies.network.SeasonPayload;
import za.co.neroland.nerotrophies.registry.ModBlocks;
import za.co.neroland.nerotrophies.season.SeasonSample;

/**
 * The Season Board (number, time left, the first three) and the Record Wall (one record a tile, counted from the top
 * left). Both read {@link ClientSeason}, so nothing is stored in the block. Draws within 32 blocks, text within 20.
 * Client only.
 */
public class SeasonPanelRenderer extends DisplayRenderer<SeasonPanelBlockEntity, SeasonPanelRenderer.S> {

    private static final double TEXT_RANGE = 20.0D;
    private static final float Z = 14.0F - 0.16F;
    private static final float FONT = 1.0F / 96.0F;

    /** One centred line: text, height in pixels, width in blocks, colour. */
    private record Line(String text, float y, float width, int colour) {
    }

    /** What the gallery's wall shows. */
    private static final List<SeasonPayload.Hall> SAMPLE = SeasonSample.everybody().hall();

    public static final class S extends DisplayRenderer.State {
        final Miniature icon = new Miniature();
        List<Line> lines = List.of();
    }

    @Override
    public S createRenderState() {
        return new S();
    }

    @Override
    protected int range() {
        return 32;
    }

    @Override
    protected boolean hasContent(SeasonPanelBlockEntity be) {
        return true;
    }

    @Override
    protected void extract(SeasonPanelBlockEntity be, S state, Level level) {
        BlockState block = be.getBlockState();
        state.icon.clear();
        if (block.is(ModBlocks.SEASON_BOARD.get())) {
            state.lines = board(ClientSeason.current());
            return;
        }
        if (!block.is(ModBlocks.RECORD_WALL.get())) {
            state.lines = List.of();
            return;
        }
        List<SeasonPayload.Hall> hall = block.getValue(DisplayProps.SAMPLE) ? SAMPLE : ClientSeason.current().hall();
        int place = RecordWallBlock.place(level, be.getBlockPos(), block);
        if (place < hall.size()) {
            SeasonPayload.Hall record = hall.get(place);
            state.icon.update(TrophyDraw.iconStack(record.icon()), level, (int) be.getBlockPos().asLong());
            state.lines = record(record);
        } else {
            state.lines = place == 0
                    ? List.of(new Line(tr("screen.nerotrophies.season.wall.empty"), 8.0F, 0.8F, TrophyColours.TEXT_2))
                    : List.of();
        }
    }

    private static List<Line> board(SeasonPayload s) {
        if (s.number() == 0) {
            long wait = s.nextAt() - ClientSeason.now();
            return List.of(new Line(tr("screen.nerotrophies.season.title"), 11.0F, 0.8F, TrophyColours.ACCENT_BRIGHT),
                    new Line(s.nextAt() > 0 && wait > 0 ? tr("screen.nerotrophies.season.next", SeasonText.left(wait))
                            : tr("screen.nerotrophies.season.none"), 7.5F, 0.8F, TrophyColours.TEXT_2));
        }
        java.util.ArrayList<Line> out = new java.util.ArrayList<>();
        out.add(new Line(tr("screen.nerotrophies.season.number", s.number()), 13.0F, 0.8F, TrophyColours.ACCENT_BRIGHT));
        out.add(new Line(tr("screen.nerotrophies.season.left", SeasonText.left(s.endsAt() - ClientSeason.now())), 11.0F,
                0.8F, TrophyColours.TEXT_2));
        if (s.best().isEmpty()) {
            out.add(new Line(tr("screen.nerotrophies.season.use"), 6.5F, 0.8F, TrophyColours.TEXT));
        }
        for (int i = 0; i < Math.min(3, s.best().size()); i++) {
            SeasonPayload.Standing e = s.best().get(i);
            out.add(new Line(tr("screen.nerotrophies.season.line", e.place(), SeasonText.name(e.name()), e.points()),
                    8.3F - i * 2.2F, 0.8F, i == 0 ? 0xFFFFD25A : TrophyColours.TEXT));
        }
        return out;
    }

    private static List<Line> record(SeasonPayload.Hall r) {
        return List.of(new Line(Component.translatable(r.title()).getString(), 7.0F, 0.8F, TrophyColours.TEXT),
                new Line(SeasonText.value(r), 4.9F, 0.8F, 0xFFFFD25A),
                new Line(SeasonText.holder(r), 2.8F, 0.8F, SeasonText.holderColour(r)));
    }

    private static String tr(String key, Object... args) {
        return Component.translatable(key, args).getString();
    }

    @Override
    protected void draw(S state, PoseStack pose, Out out) {
        if (state.icon.ready()) {
            pose.pushPose();
            pose.translate(0.5F, 11.2F / 16.0F, 13.9F / 16.0F);
            pose.scale(0.36F, 0.36F, 0.02F);
            out.item(pose, state.icon, withBlockFloor(state.lightCoords, 12));
            pose.popPose();
        }
        if (state.distanceSq > TEXT_RANGE * TEXT_RANGE) {
            return;
        }
        for (Line line : state.lines) {
            TrophyDraw.text(pose, out, line.text(), 8.0F, line.y(), Z, line.width(), FONT, line.colour());
        }
    }
}
