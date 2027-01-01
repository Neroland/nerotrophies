package za.co.neroland.nerotrophies.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import za.co.neroland.nerolandcore.client.notify.HudNotification;
import za.co.neroland.nerolandcore.client.notify.NeroNotifications;
import za.co.neroland.nerolandcore.trophy.TrophyTier;

import za.co.neroland.nerotrophies.NeroTrophiesCommon;
import za.co.neroland.nerotrophies.client.net.ClientSeason;
import za.co.neroland.nerotrophies.client.render.SeasonText;
import za.co.neroland.nerotrophies.client.render.TrophyColours;
import za.co.neroland.nerotrophies.client.render.TrophyDraw;
import za.co.neroland.nerotrophies.client.screen.SeasonBoardScreen;
import za.co.neroland.nerotrophies.client.toast.AwardSounds;
import za.co.neroland.nerotrophies.network.SeasonBoardPayload;
import za.co.neroland.nerotrophies.network.SeasonNoticePayload;

/** Opens the Season Board's screen and shows season notices in Core's notification stack. Client only. */
public final class SeasonClient {

    private SeasonClient() {
    }

    public static void init() {
        ClientSeason.onBoard = SeasonClient::board;
        ClientSeason.onNotice = SeasonClient::notice;
    }

    private static void board(SeasonBoardPayload payload) {
        Minecraft mc = Minecraft.getInstance();
        //? if >=26.2 {
        Screen now = mc.gui.screen();
        //?} else {
        /*Screen now = mc.screen;
        *///?}
        if (now instanceof SeasonBoardScreen open) {
            open.update(payload);
        } else if (payload.open() && now == null) {
            //? if >=26.2 {
            mc.gui.setScreen(new SeasonBoardScreen(payload));
            //?} else {
            /*mc.setScreen(new SeasonBoardScreen(payload));
            *///?}
        }
    }

    private static void notice(SeasonNoticePayload p) {
        if (Minecraft.getInstance().player == null) {
            return;
        }
        String key = "season.nerotrophies.notice." + p.kind();
        Object value = SeasonNoticePayload.RECORD.equals(p.kind()) ? SeasonText.time(p.number()) : p.number();
        Component body = p.title().isEmpty() ? Component.translatable(key + ".body", value)
                : Component.translatable(key + ".body", Component.translatable(p.title()), value);
        NeroNotifications.post(HudNotification.builder(NeroTrophiesCommon.MOD_ID)
                .title(Component.translatable(key)).body(body).icon(TrophyDraw.iconStack(p.icon()))
                .accent(TrophyColours.ACCENT).build());
        if (SeasonNoticePayload.STEP.equals(p.kind())) {
            TrophyTier[] tiers = {TrophyTier.BRONZE, TrophyTier.SILVER, TrophyTier.GOLD};
            AwardSounds.play(AwardSounds.forTier(tiers[Math.max(0, Math.min(2, p.number() - 1))]));
        } else if (!SeasonNoticePayload.ENDED.equals(p.kind())) {
            AwardSounds.play(AwardSounds.COLLECTION);
        }
    }
}
