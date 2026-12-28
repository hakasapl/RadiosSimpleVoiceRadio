package com.github.hakasapl.radiossimplevoiceradio.client.gui;

import com.github.hakasapl.radiossimplevoiceradio.RadiosSimpleVoiceRadio;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

public final class RadioPanelKit {

    private RadioPanelKit() {
    }

    // the nine-slice panel frame
    public static final Identifier PANEL_TEXTURE = RadiosSimpleVoiceRadio.id("textures/gui/panel.png");
    public static final int PANEL_TEX_SIZE = 24;
    public static final int PANEL_CORNER = 5;

    // colors
    public static final int COLOR_BLACK = 0xFF000000;
    public static final int COLOR_WHITE = 0xFFFFFFFF;
    public static final int COLOR_TITLE = 0xFF404040;
    public static final int COLOR_PANEL = 0xFFC6C6C6;
    public static final int COLOR_FRAME_CORNER_TR = 0xFF8B8B8B;
    public static final int COLOR_FRAME_CORNER_BL = 0xFF555555;
    public static final int COLOR_LIST_BG = 0xFF373737;
    public static final int COLOR_SELECTED_FRAME = 0xFF808080;
    public static final int COLOR_SELECTED_BG = 0xFF000000;
    public static final int COLOR_CALLSIGN_UP = 0xFFFFFFFF;
    public static final int COLOR_CALLSIGN_DOWN = 0xFF808080;
    public static final int COLOR_TUNED = 0xFF55FF55;
    public static final int COLOR_EMPTY_TEXT = 0xFF999999;
    public static final int COLOR_RED = 0xFFB03A2E;
    public static final int COLOR_RED_HOVER = 0xFFCC4A3C;
    public static final int COLOR_RED_BORDER = 0xFF5E1F16;
    public static final int COLOR_YELLOW = 0xFFC9A227;
    public static final int COLOR_YELLOW_HOVER = 0xFFDFBA3A;
    public static final int COLOR_YELLOW_BORDER = 0xFF6B5410;
    public static final int COLOR_GREEN = 0xFF3E8E42;
    public static final int COLOR_GREEN_HOVER = 0xFF4CA351;
    public static final int COLOR_GREEN_BORDER = 0xFF1F4A22;
    public static final int COLOR_DISABLED = 0xFF7C7C7C;

    /**
     * Draws the panel frame: the nine-sliced frame texture (border, bevels,
     * rounded corners) plus the solid center fill
     */
    public static void drawFrame(GuiGraphicsExtractor gui, int x, int y, int w, int h) {
        final int c = PANEL_CORNER;
        final int size = PANEL_TEX_SIZE;

        // the four corners (drawn 1:1), then the stretched edges, then the solid
        // center. The edge pieces sample the 14px-wide uniform middle of the
        // texture and stretch it to the panel's full middle.
        final int midTex = size - 2 * c;
        final int midW = w - 2 * c;
        final int midH = h - 2 * c;
        blitPanelPiece(gui, x, y, 0, 0, c, c, c, c);
        blitPanelPiece(gui, x + w - c, y, size - c, 0, c, c, c, c);
        blitPanelPiece(gui, x, y + h - c, 0, size - c, c, c, c, c);
        blitPanelPiece(gui, x + w - c, y + h - c, size - c, size - c, c, c, c, c);
        blitPanelPiece(gui, x + c, y, c, 0, midTex, c, midW, c);
        blitPanelPiece(gui, x + c, y + h - c, c, size - c, midTex, c, midW, c);
        blitPanelPiece(gui, x, y + c, 0, c, c, midTex, c, midH);
        blitPanelPiece(gui, x + w - c, y + c, size - c, c, c, midTex, c, midH);
        gui.fill(x + c, y + c, x + w - c, y + h - c, COLOR_PANEL);
    }

    /**
     * Draws the dark list inset inside the panel (rows are drawn by the list
     * on top of it): the rows sit in a #373737 band framed by 1px lines, black
     * on top/left and white on bottom/right, mirroring the panel bevel
     */
    public static void drawListInset(GuiGraphicsExtractor gui, int x, int y, int right, int bottom) {
        gui.fill(x, y, right, bottom, COLOR_LIST_BG);
        gui.fill(x - 1, y - 1, right, y, COLOR_BLACK);
        gui.fill(x - 1, y, x, bottom, COLOR_BLACK);
        gui.fill(right, y, right + 1, bottom, COLOR_WHITE);
        gui.fill(x, bottom, right + 1, bottom + 1, COLOR_WHITE);
        gui.fill(right, y - 1, right + 1, y, COLOR_FRAME_CORNER_TR);
        gui.fill(x - 1, bottom, x, bottom + 1, COLOR_FRAME_CORNER_BL);
    }

    /**
     * Draws a panel header title, centered in the header's gray area below the
     * bevel (the returned y is the top of the text)
     */
    public static void drawTitle(GuiGraphicsExtractor gui, Font font, Component title,
            int x, int y, int headerWidth, int headerHeight) {
        final int titleY = y + 3 + (headerHeight - 3 - font.lineHeight) / 2;
        gui.text(font, title, x + headerWidth / 2 - font.width(title) / 2, titleY, COLOR_TITLE, false);
    }

    /**
     * Blits one piece of the nine-slice panel texture: the (u, v) region of
     * size (regionWidth x regionHeight) stretched to (drawWidth x drawHeight)
     * at the given screen position
     */
    private static void blitPanelPiece(GuiGraphicsExtractor gui, int x, int y,
            int u, int v, int regionWidth, int regionHeight,
            int drawWidth, int drawHeight) {
        // note: the blit overload takes the draw size before the texture region size
        gui.blit(GuiPipeline.TEXTURED, PANEL_TEXTURE, x, y, u, v,
                drawWidth, drawHeight, regionWidth, regionHeight, PANEL_TEX_SIZE, PANEL_TEX_SIZE, -1);
    }
}
