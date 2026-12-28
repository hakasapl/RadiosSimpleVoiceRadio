package com.github.hakasapl.radiossimplevoiceradio.client.gui;

import java.util.ArrayList;
import java.util.List;

import org.jspecify.annotations.Nullable;

import com.github.hakasapl.radiossimplevoiceradio.client.RadiosSimpleVoiceRadioClient;
import com.github.hakasapl.radiossimplevoiceradio.client.state.RadioClientState;
import com.github.hakasapl.radiossimplevoiceradio.network.HostCallLogPayload;
import com.github.hakasapl.radiossimplevoiceradio.network.HostTextEntryPayload;
import com.github.hakasapl.radiossimplevoiceradio.network.RadioActionPayload.Action;
import com.github.hakasapl.radiossimplevoiceradio.util.ChatUtil;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

/**
 * The call log (left) and text log (right) of the station the player hosts
 */
public final class RadioHostLogScreen extends RadioScreen {
    private static final int MARGIN = 8;
    private static final int BOTTOM_PAD = 8;
    private static final int GAP = 4;
    private static final int STOP_BUTTON_PADDING = 6;
    private static final int STOP_BUTTON_MIN_WIDTH = 48;
    // from the bottom of the screen to the top of the vanilla action bar message
    private static final int ACTION_BAR_TOP = 74;
    // half of the vanilla hotbar, which is centered
    private static final int HOTBAR_HALF_WIDTH = 91;

    private RadioList callList;
    private RadioList textList;
    private int panelWidth;
    private int listHeight;

    // the state the lists were built from
    private @Nullable HostCallLogPayload shownCallLog;
    private @Nullable List<HostTextEntryPayload> shownTextLog;

    public RadioHostLogScreen() {
        super(text("host_log.title"));
    }

    // like the chat screen, portals may be entered while the panel is open
    @Override
    public boolean isAllowedInPortal() {
        return true;
    }

    // do not dim the world, the host keeps an eye on it while the log is open
    @Override
    public void extractBackground(GuiGraphicsExtractor gui) {
        this.minecraft.gui.hud.extractDeferredSubtitles();

        final int panelHeight = HEADER_HEIGHT + this.listHeight + BOTTOM_PAD;
        this.drawPanel(gui, MARGIN, MARGIN, this.panelWidth, panelHeight, this.listHeight, text("host_log.call_log"));
        this.drawPanel(gui, this.textPanelX(), MARGIN, this.panelWidth, panelHeight, this.listHeight,
                text("host_log.text_log"));
    }

    @Override
    public void onClose() {
        RadiosSimpleVoiceRadioClient.dismissHostLog();
        super.onClose();
    }

    @Override
    protected void init() {
        // both panels have to fit next to each other
        this.panelWidth = Math.min(PANEL_WIDTH, (this.width - 2 * MARGIN - GAP) / 2);
        final int listWidth = this.panelWidth - 2 * LIST_INSET;

        // the action bar stays visible, it shows the replies to the buttons
        this.listHeight = Math.max(RadioList.ROW_HEIGHT,
                this.height - ACTION_BAR_TOP - GAP - BOTTOM_PAD - MARGIN - HEADER_HEIGHT);

        this.callList = this.addRenderableWidget(new RadioList(this.minecraft, MARGIN + LIST_INSET,
                MARGIN + HEADER_HEIGHT, listWidth, this.listHeight));
        this.textList = this.addRenderableWidget(new RadioList(this.minecraft, this.textPanelX() + LIST_INSET,
                MARGIN + HEADER_HEIGHT, listWidth, this.listHeight));

        final var stop = actionButton(text("host_log.go_off_air"), RadioButton.TINT_RED, Action.STATION_DOWN,
                RadioClientState.getPlayer().live());
        // between the hotbar and the HUD indicator; a label that does not fit
        // scrolls, like on any vanilla button
        final int stopRight = this.width - RadioHudIndicator.MARGIN - RadioHudIndicator.BOX_SIZE - GAP;
        final int freeWidth = stopRight - (this.width / 2 + HOTBAR_HALF_WIDTH + GAP);
        final int stopWidth = Math.min(this.font.width(stop.getMessage()) + 2 * STOP_BUTTON_PADDING,
                Math.max(STOP_BUTTON_MIN_WIDTH, freeWidth));
        stop.setRectangle(stopWidth, RadioHudIndicator.BOX_SIZE, stopRight - stopWidth,
                this.height - RadioHudIndicator.MARGIN - RadioHudIndicator.BOX_SIZE);
        this.addRenderableWidget(stop);

        this.shownCallLog = null;
        this.shownTextLog = null;
        this.tick();
    }

    @Override
    public void tick() {
        final var callLog = RadioClientState.getCallLog();
        if (callLog != this.shownCallLog) {
            this.shownCallLog = callLog;
            this.callList.replaceEntries(callRows(callLog));
        }

        final var textLog = RadioClientState.getTextLog();
        if (textLog != this.shownTextLog) {
            this.shownTextLog = textLog;
            // keep the newest message in view, unless the host scrolled up to read
            // older ones
            final boolean follow = this.textList.isScrolledToBottom();
            this.textList.replaceEntries(textRows(textLog));
            if (follow) {
                this.textList.scrollToBottom();
            }
        }
    }

    private int textPanelX() {
        return this.width - MARGIN - this.panelWidth;
    }

    private static List<RadioList.Row> callRows(HostCallLogPayload callLog) {
        final var rows = new ArrayList<RadioList.Row>();

        rows.add(grayRow(text("host_log.pending")));
        for (final var name : callLog.pending()) {
            rows.add(new RadioList.TextRow(Component.literal(name).withColor(COLOR_YELLOW),
                    actionButton(ChatUtil.tr("call.accept"), RadioButton.TINT_GREEN, Action.CALL_ACCEPT, name),
                    actionButton(ChatUtil.tr("call.deny"), RadioButton.TINT_RED, Action.CALL_DENY, name)));
        }
        if (callLog.pending().isEmpty()) {
            rows.add(grayRow(ChatUtil.tr("call.pending_empty")));
        }

        rows.add(grayRow(text("host_log.live")));
        for (final var name : callLog.live()) {
            rows.add(new RadioList.TextRow(Component.literal(name),
                    actionButton(ChatUtil.tr("call.end"), RadioButton.TINT_RED, Action.CALL_END, name)));
        }
        if (callLog.live().isEmpty()) {
            rows.add(grayRow(ChatUtil.tr("call.list_empty")));
        }

        return rows;
    }

    private static List<RadioList.Row> textRows(List<HostTextEntryPayload> textLog) {
        if (textLog.isEmpty()) {
            return List.of(grayRow(text("host_log.no_text")));
        }

        final var rows = new ArrayList<RadioList.Row>();
        for (final var entry : textLog) {
            rows.add(new RadioList.TextRow(Component.empty()
                    .append(Component.literal(entry.from() + ": ").withColor(COLOR_GREEN))
                    .append(entry.message())));
        }
        return rows;
    }

    private static RadioList.Row grayRow(MutableComponent text) {
        return new RadioList.TextRow(text.withColor(COLOR_GRAY));
    }
}
