package com.github.hakasapl.radiossimplevoiceradio.client.gui;

import java.util.List;

import com.github.hakasapl.radiossimplevoiceradio.client.state.RadioClientState;

import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/**
 * A dialog that lists everyone who is tuned into the station the player hosts
 */
public final class RadioListenersScreen extends RadioListScreen {
    private final Screen parent;

    // the state the list was built from
    private List<String> shownListeners;

    RadioListenersScreen(Screen parent) {
        super(text("listeners.title"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        super.init();
        this.setFooterButtons(List.of(
                new RadioButton(text("listeners.close"), RadioButton.TINT_NONE, button -> this.onClose())));
        this.refresh();
    }

    @Override
    public void tick() {
        if (this.shownListeners != RadioClientState.getListeners()) {
            this.refresh();
        }
    }

    @Override
    public void onClose() {
        this.minecraft.setScreenAndShow(this.parent);
    }

    private void refresh() {
        this.shownListeners = RadioClientState.getListeners();
        this.list.replaceEntries(this.shownListeners.isEmpty()
                ? List.of(new RadioList.TextRow(text("listeners.empty").withColor(COLOR_GRAY)))
                : this.shownListeners.stream()
                        .<RadioList.Row>map(username -> new RadioList.TextRow(Component.literal(username)))
                        .toList());
    }
}
