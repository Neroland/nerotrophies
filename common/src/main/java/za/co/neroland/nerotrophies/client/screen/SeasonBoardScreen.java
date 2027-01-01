package za.co.neroland.nerotrophies.client.screen;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import com.mojang.blaze3d.platform.InputConstants;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
//? if >=1.21.9 {
import net.minecraft.client.input.MouseButtonEvent;
//?}
import net.minecraft.network.chat.Component;

import za.co.neroland.nerotrophies.client.net.ClientSeason;
import za.co.neroland.nerotrophies.client.net.ClientTrophyNet;
import za.co.neroland.nerotrophies.client.render.SeasonText;
import za.co.neroland.nerotrophies.client.render.TrophyColours;
import za.co.neroland.nerotrophies.client.render.TrophyDraw;
import za.co.neroland.nerotrophies.network.SeasonActionPayload;
import za.co.neroland.nerotrophies.network.SeasonActionPayload.Action;
import za.co.neroland.nerotrophies.network.SeasonBoardPayload;
import za.co.neroland.nerotrophies.network.SeasonPayload;
import za.co.neroland.nerotrophies.season.Crew;
import za.co.neroland.nerotrophies.season.CrewLook;
import za.co.neroland.nerotrophies.season.Medal;
import za.co.neroland.nerotrophies.season.SeasonRules;

/**
 * The Season Board's screen: the twelve challenges, the crew and the standings. It draws what the server sent and sends
 * button presses back; the server decides. Client only.
 */
public class SeasonBoardScreen extends Screen {

    private static final int GOOD = 0xFF7CF5A0;
    private static final long ARMED_MILLIS = 3_000L;
    private static final String K = "screen.nerotrophies.season.";

    private enum Tab {
        CHALLENGES, CREW, STANDINGS
    }

    /** One thing to click, filled while drawing. */
    private record Hot(int x, int y, int w, int h, Runnable action) {
    }

    private SeasonBoardPayload board;
    private Tab tab = Tab.CHALLENGES;
    private final List<Hot> hot = new ArrayList<>();
    private final List<Component> tooltip = new ArrayList<>();
    private EditBox code;
    private int name = (int) (System.nanoTime() & 0xFFFF) % CrewLook.NAMES.size();
    private int colour;
    private String armed = "";
    private long armedUntil;
    private int x;
    private int y;
    private int w;
    private int h;
    private int mouseX;
    private int mouseY;

    public SeasonBoardScreen(SeasonBoardPayload board) {
        super(Component.translatable(K + "title"));
        this.board = board;
    }

    /** A new answer from the server while the screen is open. */
    public void update(SeasonBoardPayload next) {
        // An answer without words (a refresh) keeps the last one on screen.
        this.board = next.answer().isEmpty() && next.joined() == this.board.joined() ? withAnswer(next, this.board.answer())
                : next;
    }

    private static SeasonBoardPayload withAnswer(SeasonBoardPayload p, String answer) {
        return new SeasonBoardPayload(p.open(), answer, p.joined(), p.hall(), p.manage(), p.points(), p.rows(), p.crewName(),
                p.crewColour(), p.code(), p.captain(), p.crewScore(), p.members(), p.crews(), p.standings());
    }

    @Override
    protected void init() {
        super.init();
        this.w = Math.min(400, this.width - 12);
        this.h = Math.min(252, this.height - 12);
        this.x = (this.width - this.w) / 2;
        this.y = (this.height - this.h) / 2;
        String text = this.code == null ? "" : this.code.getValue();
        this.code = new EditBox(this.font, this.x + 8, this.y + this.h - 52, 58, 14, Component.translatable(K + "code"));
        this.code.setMaxLength(Crew.CODE_LENGTH);
        this.code.setValue(text);
        this.addRenderableWidget(this.code);
    }

    @Override
    public void removed() {
        send(Action.CLOSE);
        super.removed();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    private static void send(Action action) {
        ClientTrophyNet.season(SeasonActionPayload.of(action));
    }

    // ---- drawing -----------------------------------------------------------------------------------------------------

    private void draw(GuiGraphicsExtractor g, int mx, int my) {
        this.hot.clear();
        this.tooltip.clear();
        this.mouseX = mx;
        this.mouseY = my;
        SeasonPayload season = ClientSeason.current();
        boolean running = season.number() > 0;
        g.fill(0, 0, this.width, this.height, 0x90000000);
        Gui.panel(g, this.x, this.y, this.w, this.h, TrophyColours.GLASS, TrophyColours.PANEL_EDGE);
        g.fill(this.x + 1, this.y + 1, this.x + this.w - 1, this.y + 30, TrophyColours.PANEL);
        g.fill(this.x + 1, this.y + 30, this.x + this.w - 1, this.y + 31, TrophyColours.ACCENT);
        this.header(g, season, running);
        boolean crewBox = false;
        if (running) {
            this.tabs(g);
            int top = this.y + 49;
            int bottom = this.y + this.h - 26;
            switch (this.tab) {
                case CHALLENGES -> this.challenges(g, top, bottom);
                case CREW -> {
                    crewBox = this.board.joined() && this.board.crewName().isEmpty();
                    this.crew(g, top, bottom);
                }
                case STANDINGS -> this.standings(g, top, bottom);
            }
        } else {
            this.idle(g, season);
        }
        this.code.setVisible(crewBox);
        this.footer(g, running);
    }

    private void header(GuiGraphicsExtractor g, SeasonPayload season, boolean running) {
        Component title = running ? Component.translatable(K + "number", season.number()) : this.title;
        Gui.text(g, this.font, title, this.x + 8, this.y + 6, TrophyColours.ACCENT_BRIGHT);
        if (!running) {
            return;
        }
        Gui.text(g, this.font, Component.translatable(K + "left", SeasonText.left(season.endsAt() - ClientSeason.now())),
                this.x + 8, this.y + 18, TrophyColours.TEXT_2);
        if (this.board.joined()) {
            int points = this.board.points();
            Medal has = null;
            Medal next = null;
            for (Medal m : Medal.values()) {
                if (points >= SeasonRules.needed(m, this.board.rows().size())) {
                    has = m;
                } else if (next == null) {
                    next = m;
                }
            }
            String line = tr("points", points);
            if (has != null) {
                line = line + "  " + tr("medal." + has.id());
            }
            this.right(g, line, this.y + 6, has == null ? TrophyColours.TEXT : TrophyColours.ink(has.tier()));
            this.right(g, next == null ? tr("medal.best") : tr("medal.next", SeasonRules.needed(next, this.board.rows().size()) - points, tr("medal." + next.id())),
                    this.y + 18, TrophyColours.TEXT_2);
        } else {
            this.right(g, tr(season.players() == 1 ? "players.one" : "players", season.players()), this.y + 18,
                    TrophyColours.TEXT_2);
        }
    }

    private void tabs(GuiGraphicsExtractor g) {
        int each = (this.w - 16) / 3;
        for (Tab t : Tab.values()) {
            int tx = this.x + 8 + t.ordinal() * each;
            boolean on = t == this.tab;
            g.fill(tx, this.y + 33, tx + each - 2, this.y + 46, on ? TrophyColours.ACCENT_DIM : TrophyColours.PANEL);
            String label = tr("tab." + t.name().toLowerCase(Locale.ROOT));
            Gui.text(g, this.font, label, tx + (each - 2 - this.font.width(label)) / 2, this.y + 36,
                    on ? TrophyColours.TEXT : TrophyColours.TEXT_2);
            this.hot.add(new Hot(tx, this.y + 33, each - 2, 13, () -> this.tab = t));
        }
    }

    private void challenges(GuiGraphicsExtractor g, int top, int bottom) {
        List<SeasonBoardPayload.Row> rows = this.board.rows();
        int lines = Math.max(1, (rows.size() + 1) / 2);
        int cellH = Math.min(30, (bottom - top) / lines);
        int cellW = (this.w - 20) / 2;
        long now = ClientSeason.now();
        for (int i = 0; i < rows.size(); i++) {
            SeasonBoardPayload.Row row = rows.get(i);
            int cx = this.x + 8 + (i % 2) * (cellW + 4);
            int cy = top + i / 2 * cellH;
            boolean open = row.opensAt() <= now;
            int reached = 0;
            for (int step : row.steps()) {
                if (row.done() >= step) {
                    reached++;
                }
            }
            g.fill(cx, cy, cx + cellW, cy + cellH - 2, TrophyColours.PANEL);
            Gui.item(g, TrophyDraw.iconStack(row.icon()), cx + 3, cy + (cellH - 18) / 2);
            String title = Component.translatable(row.title()).getString();
            Gui.text(g, this.font, Gui.fit(this.font, title, cellW - 27), cx + 23, cy + 3,
                    open ? reached == row.steps().size() ? GOOD : TrophyColours.TEXT : TrophyColours.TEXT_FAINT);
            if (!open) {
                Gui.text(g, this.font, Gui.fit(this.font, tr("opens", SeasonText.left(row.opensAt() - now)), cellW - 27),
                        cx + 23, cy + 14, TrophyColours.TEXT_FAINT);
            } else {
                int goal = row.steps().get(Math.min(reached, row.steps().size() - 1));
                String count = String.format(Locale.ROOT, "%,d/%,d", Math.min(row.done(), goal), goal);
                int barW = cellW - 30 - this.font.width(count) - 4;
                this.bar(g, cx + 23, cy + 15, barW, row, reached);
                Gui.text(g, this.font, count, cx + cellW - 4 - this.font.width(count), cy + 14, TrophyColours.TEXT_2);
            }
            if (Gui.inside(this.mouseX, this.mouseY, cx, cy, cellW, cellH - 2)) {
                this.tooltip.add(Component.translatable(row.title()));
                Medal[] medals = Medal.values();
                for (int s = 0; s < row.steps().size(); s++) {
                    int colour = TrophyColours.ink(medals[s].tier()) & 0xFFFFFF;
                    this.tooltip.add(Component.translatable(K + (s == 0 ? "step.one" : "step"),
                            String.format(Locale.ROOT, "%,d", row.steps().get(s)), s + 1)
                            .withStyle(style -> style.withColor(colour)));
                }
                if (row.daily() > 0) {
                    this.tooltip.add(Component.translatable(K + "daily", String.format(Locale.ROOT, "%,d", row.daily()))
                            .withStyle(net.minecraft.ChatFormatting.GRAY));
                }
            }
        }
    }

    /** Three parts, one a step, each in its medal's colour. */
    private void bar(GuiGraphicsExtractor g, int bx, int by, int bw, SeasonBoardPayload.Row row, int reached) {
        int parts = row.steps().size();
        int each = (bw - (parts - 1)) / parts;
        long from = 0;
        for (int s = 0; s < parts; s++) {
            int px = bx + s * (each + 1);
            long to = row.steps().get(s);
            float share = s < reached ? 1.0F : Math.max(0.0F, Math.min(1.0F, (row.done() - from) / (float) Math.max(1, to - from)));
            g.fill(px, by, px + each, by + 5, TrophyColours.TRACK);
            g.fill(px, by, px + Math.round(each * share), by + 5, TrophyColours.ink(Medal.values()[s].tier()));
            from = to;
        }
    }

    private void crew(GuiGraphicsExtractor g, int top, int bottom) {
        int half = (this.w - 20) / 2;
        int lx = this.x + 8;
        int rx = lx + half + 4;
        g.fill(lx, top, lx + half, bottom - 2, TrophyColours.PANEL);
        g.fill(rx, top, rx + half, bottom - 2, TrophyColours.PANEL);
        if (!this.board.joined()) {
            this.wrapped(g, tr("crew.join_first"), lx + 5, top + 5, half - 10, TrophyColours.TEXT_2);
        } else if (this.board.crewName().isEmpty()) {
            this.newCrew(g, lx, top, half, bottom);
        } else {
            this.ownCrew(g, lx, top, half, bottom);
        }
        Gui.text(g, this.font, tr("crew.all"), rx + 5, top + 5, TrophyColours.TEXT_2);
        int ly = top + 18;
        if (this.board.crews().isEmpty()) {
            Gui.text(g, this.font, tr("crew.none"), rx + 5, ly, TrophyColours.TEXT_FAINT);
        }
        for (SeasonBoardPayload.CrewLine c : this.board.crews()) {
            if (ly + 10 > bottom - 2) {
                break;
            }
            String score = String.valueOf(c.score());
            String label = tr("crew.line", Component.translatable(CrewLook.nameKey(c.name())).getString(), c.members());
            Gui.text(g, this.font, Gui.fit(this.font, label, half - 16 - this.font.width(score)), rx + 5, ly,
                    SeasonText.crewColour(c.colour()));
            Gui.text(g, this.font, score, rx + half - 5 - this.font.width(score), ly,
                    c.yours() ? TrophyColours.TEXT : TrophyColours.TEXT_2);
            ly += 11;
        }
    }

    private void newCrew(GuiGraphicsExtractor g, int lx, int top, int half, int bottom) {
        Gui.text(g, this.font, tr("crew.new"), lx + 5, top + 5, TrophyColours.TEXT_2);
        String shown = Component.translatable(CrewLook.nameKey(CrewLook.NAMES.get(this.name))).getString();
        int rgb = 0xFF000000 | CrewLook.COLOURS.get(this.colour).rgb();
        this.button(g, lx + 5, top + 17, 14, "<", true, () -> this.name = Math.floorMod(this.name - 1, CrewLook.NAMES.size()));
        this.button(g, lx + half - 19, top + 17, 14, ">", true,
                () -> this.name = Math.floorMod(this.name + 1, CrewLook.NAMES.size()));
        Gui.text(g, this.font, shown, lx + (half - this.font.width(shown)) / 2, top + 20, rgb);
        int n = CrewLook.COLOURS.size();
        int each = Math.min(18, (half - 10) / n);
        for (int i = 0; i < n; i++) {
            int index = i;
            int sx = lx + (half - each * n) / 2 + i * each;
            g.fill(sx, top + 35, sx + each - 2, top + 45, i == this.colour ? TrophyColours.TEXT : TrophyColours.PANEL_EDGE);
            g.fill(sx + 1, top + 36, sx + each - 3, top + 44, 0xFF000000 | CrewLook.COLOURS.get(i).rgb());
            this.hot.add(new Hot(sx, top + 35, each - 2, 10, () -> this.colour = index));
        }
        this.button(g, lx + 5, top + 50, half - 10, tr("crew.create"), true, () -> ClientTrophyNet.season(
                new SeasonActionPayload(Action.CREATE_CREW, CrewLook.NAMES.get(this.name),
                        CrewLook.COLOURS.get(this.colour).id(), 0)));
        int by = bottom - 20;
        Gui.text(g, this.font, Gui.fit(this.font, tr("crew.with_code"), half - 10), lx + 5, by - 12, TrophyColours.TEXT_2);
        this.code.setX(lx + 5);
        this.code.setY(by);
        this.button(g, lx + 68, by, half - 73, tr("crew.join"), this.code.getValue().length() == Crew.CODE_LENGTH,
                () -> ClientTrophyNet.season(new SeasonActionPayload(Action.JOIN_CREW,
                        this.code.getValue().toUpperCase(Locale.ROOT), "", 0)));
    }

    private void ownCrew(GuiGraphicsExtractor g, int lx, int top, int half, int bottom) {
        Gui.text(g, this.font, Component.translatable(CrewLook.nameKey(this.board.crewName())), lx + 5, top + 5,
                SeasonText.crewColour(this.board.crewColour()));
        String score = tr("points", this.board.crewScore());
        Gui.text(g, this.font, score, lx + half - 5 - this.font.width(score), top + 5, TrophyColours.TEXT);
        Gui.text(g, this.font, tr("crew.code", this.board.code()), lx + 5, top + 17, TrophyColours.TEXT_2);
        int ly = top + 32;
        for (int i = 0; i < this.board.members().size(); i++) {
            SeasonPayload.Standing m = this.board.members().get(i);
            boolean mayRemove = this.board.captain() && !m.you();
            String points = String.valueOf(m.points());
            int right = lx + half - (mayRemove ? 20 : 5);
            Gui.text(g, this.font, Gui.fit(this.font, SeasonText.name(m.name()), half - 30 - this.font.width(points)),
                    lx + 5, ly, m.you() ? TrophyColours.ACCENT_BRIGHT : TrophyColours.TEXT);
            Gui.text(g, this.font, points, right - this.font.width(points), ly, TrophyColours.TEXT_2);
            if (mayRemove) {
                int index = i;
                this.twice(g, "remove" + i, lx + half - 16, ly - 2, 11, "x", "?", () -> ClientTrophyNet.season(
                        new SeasonActionPayload(Action.REMOVE_MEMBER, "", "", index)));
            }
            ly += 12;
        }
        this.twice(g, "leave_crew", lx + 5, bottom - 20, half - 10, tr("crew.leave"), tr("sure"),
                () -> send(Action.LEAVE_CREW));
    }

    private void standings(GuiGraphicsExtractor g, int top, int bottom) {
        int half = (this.w - 20) / 2;
        int lx = this.x + 8;
        int rx = lx + half + 4;
        g.fill(lx, top, lx + half, bottom - 2, TrophyColours.PANEL);
        g.fill(rx, top, rx + half, bottom - 2, TrophyColours.PANEL);
        Gui.text(g, this.font, tr("standings"), lx + 5, top + 5, TrophyColours.TEXT_2);
        int ly = top + 18;
        for (SeasonPayload.Standing s : this.board.standings()) {
            if (ly + 10 > bottom - 2) {
                break;
            }
            String points = String.valueOf(s.points());
            String label = tr("place", s.place(), s.you() && s.name().isEmpty() ? tr("you") : SeasonText.name(s.name()));
            Gui.text(g, this.font, Gui.fit(this.font, label, half - 16 - this.font.width(points)), lx + 5, ly,
                    s.you() ? TrophyColours.ACCENT_BRIGHT : TrophyColours.TEXT);
            Gui.text(g, this.font, points, lx + half - 5 - this.font.width(points), ly, TrophyColours.TEXT_2);
            ly += 11;
        }
        Gui.text(g, this.font, tr("hall"), rx + 5, top + 5, TrophyColours.TEXT_2);
        ly = top + 18;
        List<SeasonPayload.Hall> hall = ClientSeason.current().hall();
        if (hall.isEmpty()) {
            Gui.text(g, this.font, tr("wall.empty"), rx + 5, ly, TrophyColours.TEXT_FAINT);
        }
        for (SeasonPayload.Hall r : hall) {
            if (ly + 20 > bottom - 2) {
                break;
            }
            String value = SeasonText.value(r);
            Gui.text(g, this.font, Gui.fit(this.font, Component.translatable(r.title()).getString(),
                    half - 16 - this.font.width(value)), rx + 5, ly, TrophyColours.TEXT);
            Gui.text(g, this.font, value, rx + half - 5 - this.font.width(value), ly, 0xFFFFD25A);
            Gui.text(g, this.font, Gui.fit(this.font, SeasonText.holder(r), half - 10), rx + 5, ly + 9,
                    SeasonText.holderColour(r));
            ly += 22;
        }
    }

    private void idle(GuiGraphicsExtractor g, SeasonPayload season) {
        long wait = season.nextAt() - ClientSeason.now();
        int ly = this.wrapped(g, season.nextAt() > 0 && wait > 0 ? tr("next", SeasonText.left(wait)) : tr("none"),
                this.x + 8, this.y + 42, this.w - 16, TrophyColours.TEXT);
        ly = this.wrapped(g, tr("about"), this.x + 8, ly + 8, this.w - 16, TrophyColours.TEXT_2);
        if (this.board.manage()) {
            this.button(g, this.x + 8, ly + 10, 130, tr("start"), true, () -> send(Action.START));
        }
    }

    private void footer(GuiGraphicsExtractor g, boolean running) {
        int fy = this.y + this.h - 21;
        int right = this.x + this.w - 8;
        if (running) {
            int bw = 76;
            right -= bw;
            if (this.board.joined()) {
                this.twice(g, "leave", right, fy, bw, tr("leave"), tr("sure"), () -> send(Action.LEAVE));
                if (Gui.inside(this.mouseX, this.mouseY, right, fy, bw, 14)) {
                    this.tooltip.add(Component.translatable(K + "leave.hint"));
                }
            } else {
                this.button(g, right, fy, bw, tr("join"), true, () -> send(Action.JOIN));
            }
            right -= 6;
        }
        boolean on = this.board.hall();
        int bx = this.x + 8;
        Gui.panel(g, bx, fy + 2, 10, 10, TrophyColours.TRACK, on ? TrophyColours.ACCENT : TrophyColours.STEEL);
        if (on) {
            g.fill(bx + 2, fy + 4, bx + 8, fy + 10, TrophyColours.ACCENT_BRIGHT);
        }
        String label = Gui.fit(this.font, tr("hall.switch"), 190);
        Gui.text(g, this.font, label, bx + 14, fy + 3, TrophyColours.TEXT_2);
        int labelW = 14 + this.font.width(label);
        this.hot.add(new Hot(bx, fy, labelW, 14, () -> send(on ? Action.HALL_OFF : Action.HALL_ON)));
        if (Gui.inside(this.mouseX, this.mouseY, bx, fy, labelW, 14)) {
            this.tooltip.add(Component.translatable(K + "hall.hint"));
            this.tooltip.add(Component.translatable(K + "hall.hint2"));
        }
        if (!this.board.answer().isEmpty()) {
            int from = bx + labelW + 8;
            Gui.text(g, this.font, Gui.fit(this.font, Component.translatable(this.board.answer()).getString(), right - from),
                    from, fy + 3, TrophyColours.ACCENT_BRIGHT);
        }
    }

    // ---- small parts -------------------------------------------------------------------------------------------------

    private static String tr(String key, Object... args) {
        return Component.translatable(K + key, args).getString();
    }

    private void right(GuiGraphicsExtractor g, String text, int ty, int colour) {
        Gui.text(g, this.font, text, this.x + this.w - 8 - this.font.width(text), ty, colour);
    }

    private int wrapped(GuiGraphicsExtractor g, String text, int tx, int ty, int width, int colour) {
        int ly = ty;
        for (net.minecraft.util.FormattedCharSequence line : this.font.split(Component.literal(text), width)) {
            g.text(this.font, line, tx, ly, colour, false);
            ly += 11;
        }
        return ly;
    }

    private void button(GuiGraphicsExtractor g, int bx, int by, int bw, String label, boolean on, Runnable action) {
        boolean over = on && Gui.inside(this.mouseX, this.mouseY, bx, by, bw, 14);
        Gui.panel(g, bx, by, bw, 14, over ? TrophyColours.ACCENT_DIM : TrophyColours.G_DARK,
                on ? TrophyColours.ACCENT : TrophyColours.STEEL_DK);
        String fitted = Gui.fit(this.font, label, bw - 4);
        Gui.text(g, this.font, fitted, bx + (bw - this.font.width(fitted) + 1) / 2, by + 3,
                on ? TrophyColours.TEXT : TrophyColours.TEXT_FAINT);
        if (on) {
            this.hot.add(new Hot(bx, by, bw, 14, action));
        }
    }

    /** A button that asks once more: the second click within three seconds does it. */
    private void twice(GuiGraphicsExtractor g, String id, int bx, int by, int bw, String label, String again,
            Runnable action) {
        boolean ready = this.armed.equals(id) && System.currentTimeMillis() < this.armedUntil;
        this.button(g, bx, by, bw, ready ? again : label, true, () -> {
            if (ready) {
                this.armed = "";
                action.run();
            } else {
                this.armed = id;
                this.armedUntil = System.currentTimeMillis() + ARMED_MILLIS;
            }
        });
    }

    private boolean click(double mx, double my, int button) {
        if (button != InputConstants.MOUSE_BUTTON_LEFT) {
            return false;
        }
        for (Hot spot : List.copyOf(this.hot)) {
            if (Gui.inside(mx, my, spot.x(), spot.y(), spot.w(), spot.h())) {
                spot.action().run();
                return true;
            }
        }
        return false;
    }

    private void hints(GuiGraphicsExtractor g, int mx, int my) {
        if (!this.tooltip.isEmpty()) {
            Gui.tooltip(g, this.font, this.tooltip, mx, my);
        }
    }

    //? if >=1.21.9 {
    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        return this.click(event.x(), event.y(), event.button()) || super.mouseClicked(event, doubleClick);
    }
    //?} else {
    /*@Override
    public boolean mouseClicked(double mx, double my, int button) {
        return this.click(mx, my, button) || super.mouseClicked(mx, my, button);
    }
    *///?}

    //? if >=26.4 {
    @Override
    public void extractBackground(GuiGraphicsExtractor g) {
        // The panel brings its own.
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g) {
        this.draw(g, g.mouseX(), g.mouseY());
        super.extractRenderState(g);
        this.hints(g, g.mouseX(), g.mouseY());
    }
    //?} else if >=26.1 {
    /*@Override
    public void extractBackground(GuiGraphicsExtractor g, int mx, int my, float partialTick) {
        // The panel brings its own.
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float partialTick) {
        this.draw(g, mx, my);
        super.extractRenderState(g, mx, my, partialTick);
        this.hints(g, mx, my);
    }
    *///?} else if >=1.20.2 {
    /*@Override
    public void renderBackground(GuiGraphicsExtractor g, int mx, int my, float partialTick) {
        // The panel brings its own.
    }

    @Override
    public void render(GuiGraphicsExtractor g, int mx, int my, float partialTick) {
        this.draw(g, mx, my);
        super.render(g, mx, my, partialTick);
        this.hints(g, mx, my);
    }
    *///?} else {
    /*@Override
    public void render(GuiGraphicsExtractor g, int mx, int my, float partialTick) {
        this.draw(g, mx, my);
        super.render(g, mx, my, partialTick);
        this.hints(g, mx, my);
    }
    *///?}
}
