package com.github.hakasapl.radiossimplevoiceradio.client.gui;

import java.util.ArrayList;
import java.util.List;

import org.jspecify.annotations.Nullable;

import com.github.hakasapl.radiossimplevoiceradio.client.RadiosSimpleVoiceRadioClient;
import com.github.hakasapl.radiossimplevoiceradio.client.state.RadioClientState;
import com.github.hakasapl.radiossimplevoiceradio.network.PlayerStatePayload;
import com.github.hakasapl.radiossimplevoiceradio.network.RadioActionPayload;
import com.github.hakasapl.radiossimplevoiceradio.network.RadioActionPayload.Action;
import com.github.hakasapl.radiossimplevoiceradio.network.SendTextPayload;
import com.github.hakasapl.radiossimplevoiceradio.network.StationListPayload;
import com.github.hakasapl.radiossimplevoiceradio.network.StationListPayload.StationInfo;
import com.github.hakasapl.radiossimplevoiceradio.util.ChatUtil;

import net.minecraft.client.gui.components.Button;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

/**
 * The list of all stations, with buttons for the picked one, or one to create
 * another if none is picked. The server keeps the list up to date while this is open.
 */
public final class RadioStationScreen extends RadioListScreen {
    private static final int CALLSIGN_LENGTH = 4;
    private static final int COLOR_WHITE = 0xFFFFFF;

    // the station picked in the list, or empty
    private String selected;
    private boolean scrollToSelected;

    // the state the widgets were built from
    private StationListPayload shownStations;
    private PlayerStatePayload shownPlayer;

    public RadioStationScreen() {
        super(text("station_list.title"));

        // start with the station the player is most likely here for
        final var player = RadioClientState.getPlayer();
        this.selected = player.tuned().isEmpty() ? player.pending() : player.tuned();
    }

    @Override
    protected void init() {
        super.init();
        this.scrollToSelected = true;
        this.refresh();
    }

    @Override
    public void tick() {
        if (this.shownStations != RadioClientState.getStations() || this.shownPlayer != RadioClientState.getPlayer()) {
            this.refresh();
        }
    }

    // a click on an empty part of the panel goes back to no station
    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean isDoubleClick) {
        if (super.mouseClicked(event, isDoubleClick)) {
            return true;
        }

        final int x = (int) event.x();
        final int y = (int) event.y();
        // disabled buttons do not take the click, but are not empty either
        if (!event.isLeftMouse() || !this.panel().containsPoint(x, y)
                || this.footerButtons.stream().anyMatch(button -> button.getRectangle().containsPoint(x, y))) {
            return false;
        }

        this.select("");
        return true;
    }

    private void refresh() {
        this.shownStations = RadioClientState.getStations();
        this.shownPlayer = RadioClientState.getPlayer();
        this.refreshList();
        this.refreshFooter();
    }

    private void refreshList() {
        final var rows = new ArrayList<RadioList.Row>();
        for (final var station : this.shownStations.stations()) {
            final var callsign = station.callsign();
            final int color = station.isUp() ? COLOR_WHITE : COLOR_GRAY;
            rows.add(new RadioList.SelectRow(callsign,
                    Component.literal(callsign)
                            .withColor(callsign.equals(this.shownPlayer.tuned()) ? COLOR_GREEN : color),
                    text(station.isUp() ? "station_list.on_air" : "station_list.off_air").withColor(color),
                    () -> callsign.equals(this.selected),
                    // picking it again goes back to no station
                    () -> this.select(callsign.equals(this.selected) ? "" : callsign),
                    () -> this.tuneIn(station)));
        }
        if (rows.isEmpty()) {
            rows.add(new RadioList.TextRow(this.emptyMessage().withColor(COLOR_GRAY)));
        }
        this.list.replaceEntries(rows);

        // only once, and not before the stations are there
        if (this.scrollToSelected && this.shownStations != RadioClientState.UNKNOWN_STATIONS) {
            this.scrollToSelected = false;
            this.list.scrollToRow(this.selected);
        }
    }

    private MutableComponent emptyMessage() {
        if (!RadiosSimpleVoiceRadioClient.isOnServer()) {
            return text("station_list.not_on_server");
        }

        return this.shownStations == RadioClientState.UNKNOWN_STATIONS ? text("station_list.loading")
                : ChatUtil.tr("station.list_empty");
    }

    private void select(String callsign) {
        this.selected = callsign;
        this.refreshFooter();
    }

    private void tuneIn(StationInfo station) {
        // the first click of the double click may have unpicked it
        this.select(station.callsign());
        if (station.isUp()) {
            RadiosSimpleVoiceRadioClient.send(new RadioActionPayload(Action.TUNE_IN, station.callsign()));
        }
    }

    private void refreshFooter() {
        final var station = this.findSelected();
        if (station != null) {
            this.addStationButtons(station);
            return;
        }

        final Button create = new RadioButton(text("station_list.create"), RadioButton.TINT_NONE,
                button -> this.openCreateDialog());
        create.active = this.shownStations.canAdd();
        this.setFooterButtons(List.of(create));
    }

    private void addStationButtons(StationInfo station) {
        final var player = this.shownPlayer;
        final var callsign = station.callsign();
        final boolean isUp = station.isUp();
        final boolean isOnCall = !player.live().isEmpty();
        final boolean isOwnOffAir = station.canOperate() && !isUp;

        final Button tune;
        if (callsign.equals(player.tuned())) {
            tune = actionButton(text("station_list.tune_out"), RadioButton.TINT_RED, Action.TUNE_OUT, "");
        } else {
            tune = actionButton(text("station_list.tune_in"), RadioButton.TINT_NONE, Action.TUNE_IN, callsign);
            // a call has to end before the player can switch
            tune.active = isUp && !isOnCall;
        }

        // a player has one call at a time, so it can be ended from every station
        final Button call;
        if (!player.pending().isEmpty()) {
            call = actionButton(text("station_list.cancel_call"), RadioButton.TINT_YELLOW, Action.CALL_OUT, "");
        } else if (isOnCall) {
            call = actionButton(ChatUtil.tr("call.end"), RadioButton.TINT_RED, Action.CALL_OUT, "");
        } else if (isOwnOffAir) {
            // once it is up, the host log replaces this screen
            call = actionButton(text("station_list.go_on_air"), RadioButton.TINT_NONE, Action.STATION_UP, callsign);
        } else {
            call = actionButton(text("station_list.call_in"), RadioButton.TINT_NONE, Action.CALL_IN, callsign);
            call.active = isUp;
        }

        final Button textIn = new RadioButton(text("station_list.text_in"), RadioButton.TINT_NONE,
                button -> this.openTextDialog(callsign));
        textIn.active = isUp;

        final var buttons = new ArrayList<>(List.of(tune, call, textIn));
        if (station.canOperate()) {
            final var delete = actionButton(text("station_list.delete"), RadioButton.TINT_RED, Action.STATION_DEL,
                    callsign);
            delete.active = !isUp;
            buttons.add(delete);
        }
        this.setFooterButtons(buttons);
    }

    private void openCreateDialog() {
        this.minecraft.setScreenAndShow(new RadioInputScreen(this, text("station_list.create"),
                text("create_station.hint"), text("create_station.submit"), CALLSIGN_LENGTH,
                callsign -> callsign.matches("[A-Za-z]{4}"),
                callsign -> RadiosSimpleVoiceRadioClient.send(new RadioActionPayload(Action.STATION_ADD, callsign))));
    }

    private void openTextDialog(String callsign) {
        this.minecraft.setScreenAndShow(new RadioInputScreen(this, text("text_in.title", callsign),
                text("text_in.hint"), text("text_in.submit"), SendTextPayload.MAX_MESSAGE_LENGTH,
                message -> !message.isBlank(),
                message -> RadiosSimpleVoiceRadioClient.send(new SendTextPayload(callsign, message))));
    }

    private @Nullable StationInfo findSelected() {
        for (final var station : this.shownStations.stations()) {
            if (station.callsign().equals(this.selected)) {
                return station;
            }
        }
        return null;
    }
}
