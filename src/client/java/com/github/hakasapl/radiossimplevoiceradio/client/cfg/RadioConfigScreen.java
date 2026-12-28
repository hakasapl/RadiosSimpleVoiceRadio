package com.github.hakasapl.radiossimplevoiceradio.client.cfg;

import com.github.hakasapl.radiossimplevoiceradio.cfg.RadiosSimpleVoiceRadioConfig;
import com.github.hakasapl.radiossimplevoiceradio.util.ChatUtil;

import net.minecraft.client.Minecraft;
import net.minecraft.client.OptionInstance;
import net.minecraft.client.Options;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.options.OptionsSubScreen;
import net.minecraft.network.chat.Component;

public final class RadioConfigScreen extends OptionsSubScreen {
    private static final String KEY_PREFIX = ChatUtil.KEY_PREFIX + "options.";
    private static final String KEY_MAX_STATIONS = KEY_PREFIX + "max_stations_per_user";
    private static final String KEY_QUICK_COMMANDS = KEY_PREFIX + "quick_commands";

    public RadioConfigScreen(Screen parent) {
        super(parent, Minecraft.getInstance().options, RadioKeybinds.RADIO_CATEGORY.label());
    }

    @Override
    protected void addOptions() {
        final var config = RadiosSimpleVoiceRadioClientConfig.get();
        final var serverConfig = RadiosSimpleVoiceRadioConfig.get();
        list.addSmall(
                OptionInstance.createBoolean(KEY_PREFIX + "show_host_icon",
                        config.isShowIconWhenHosting(),
                        config::setShowIconWhenHosting),
                OptionInstance.createBoolean(KEY_PREFIX + "show_tuned_icon",
                        config.isShowIconWhenTunedIn(),
                        config::setShowIconWhenTunedIn),
                // server settings
                new OptionInstance<>(KEY_MAX_STATIONS,
                        OptionInstance.cachedConstantTooltip(Component.translatable(KEY_MAX_STATIONS + ".tooltip")),
                        RadioConfigScreen::maxStationsLabel,
                        new OptionInstance.IntRange(
                                RadiosSimpleVoiceRadioConfig.UNLIMITED_STATIONS,
                                RadiosSimpleVoiceRadioConfig.MAX_STATIONS_PER_USER_CAP),
                        serverConfig.getMaxStationsPerUser(),
                        serverConfig::setMaxStationsPerUser),
                OptionInstance.createBoolean(KEY_QUICK_COMMANDS,
                        OptionInstance.cachedConstantTooltip(Component.translatable(KEY_QUICK_COMMANDS + ".tooltip")),
                        serverConfig.isQuickCommandsEnabled(),
                        serverConfig::setQuickCommands));
    }

    private static Component maxStationsLabel(Component caption, int value) {
        return value == RadiosSimpleVoiceRadioConfig.UNLIMITED_STATIONS
                ? Options.genericValueLabel(caption, Component.translatable(KEY_MAX_STATIONS + ".unlimited"))
                : Options.genericValueLabel(caption, value);
    }
}
