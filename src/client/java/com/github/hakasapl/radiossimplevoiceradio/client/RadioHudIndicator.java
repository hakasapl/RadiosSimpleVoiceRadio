package com.github.hakasapl.radiossimplevoiceradio.client;

import com.github.hakasapl.radiossimplevoiceradio.RadiosSimpleVoiceRadio;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;

public class RadioHudIndicator {

    private static final int BOX_SIZE = 32;
    private static final int MARGIN = 4;
    private static final int ICON_SIZE = 16;
    private static final int ICON_TOP_PAD = 3;
    private static final int CALLSIGN_Y = 22;
    private static final int COLOR_CALLSIGN = 0xFFFFFFFF;

    private static final Identifier RADIO_TEXTURE = RadiosSimpleVoiceRadio.id("textures/hud/radio.png");

    private static final Identifier TOWER_TEXTURE = RadiosSimpleVoiceRadio.id("textures/hud/host.png");

    private RadioHudIndicator() {
    }

    public static void render(GuiGraphicsExtractor context, DeltaTracker tickCounter) {
        final var config = RadioClientConfig.get();
        final boolean showHostIcon = RadioClientState.isHosting() && config.isShowIconWhenHosting();
        final boolean showTunedIcon = RadioClientState.isTunedIn() && config.isShowIconWhenTunedIn();
        if (!showHostIcon && !showTunedIcon) {
            // nothing to draw
            return;
        }

        final Minecraft mc = Minecraft.getInstance();

        // position in bottom right corner
        final int x = context.guiWidth() - MARGIN - BOX_SIZE;
        final int y = context.guiHeight() - MARGIN - BOX_SIZE;

        // mod icon, centered near the top
        final int iconX = x + (BOX_SIZE - ICON_SIZE) / 2;
        final int iconY = y + ICON_TOP_PAD;

        // hosting takes precedence over tuned-in, like before
        final var texture = showHostIcon ? TOWER_TEXTURE : RADIO_TEXTURE;
        context.blit(texture, iconX, iconY, iconX + ICON_SIZE, iconY + ICON_SIZE, 0, 1, 0, 1);

        // callsign, centered under the icon
        final var callsign = showHostIcon ? RadioClientState.getHostCallsign()
                : RadioClientState.getTunedCallsign();
        context.centeredText(mc.font, callsign, x + BOX_SIZE / 2, y + CALLSIGN_Y, COLOR_CALLSIGN);
    }
}