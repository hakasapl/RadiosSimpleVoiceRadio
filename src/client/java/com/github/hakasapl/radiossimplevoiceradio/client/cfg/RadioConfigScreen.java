package com.github.hakasapl.radiossimplevoiceradio.client.cfg;

import com.github.hakasapl.radiossimplevoiceradio.cfg.RadiosSimpleVoiceRadioConfig;

import net.minecraft.client.Minecraft;
import net.minecraft.client.OptionInstance;
import net.minecraft.client.Options;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.options.OptionsSubScreen;

import net.minecraft.network.chat.Component;

public class RadioConfigScreen extends OptionsSubScreen {

        public RadioConfigScreen(Screen parent) {
                super(parent, Minecraft.getInstance().options,
                                Component.translatable("radios_simple_voice_radio.options.title"));
        }

        @Override
        protected void addOptions() {
                final RadiosSimpleVoiceRadioClientConfig config = RadiosSimpleVoiceRadioClientConfig.get();
                final RadiosSimpleVoiceRadioConfig serverConfig = RadiosSimpleVoiceRadioConfig.get();
                list.addSmall(
                                OptionInstance.createBoolean("radios_simple_voice_radio.options.show_host_icon",
                                                config.isShowIconWhenHosting(),
                                                config::setShowIconWhenHosting),
                                OptionInstance.createBoolean("radios_simple_voice_radio.options.show_tuned_icon",
                                                config.isShowIconWhenTunedIn(),
                                                config::setShowIconWhenTunedIn),
                                //
                                // SERVER SIDE SETTINGS
                                //
                                new OptionInstance<>("radios_simple_voice_radio.options.max_stations_per_user",
                                                OptionInstance.cachedConstantTooltip(Component
                                                                .translatable("radios_simple_voice_radio.options.max_stations_per_user.tooltip")),
                                                (caption, value) -> value == RadiosSimpleVoiceRadioConfig.UNLIMITED_STATIONS
                                                                ? Options.genericValueLabel(caption,
                                                                                Component.translatable(
                                                                                                "radios_simple_voice_radio.options.max_stations_per_user.unlimited"))
                                                                : Options.genericValueLabel(caption, value),
                                                new OptionInstance.IntRange(
                                                                RadiosSimpleVoiceRadioConfig.UNLIMITED_STATIONS,
                                                                RadiosSimpleVoiceRadioConfig.MAX_STATIONS_PER_USER_CAP),
                                                serverConfig.getMaxStationsPerUser(),
                                                serverConfig::setMaxStationsPerUser),
                                OptionInstance.createBoolean("radios_simple_voice_radio.options.quick_commands",
                                                OptionInstance.cachedConstantTooltip(Component
                                                                .translatable("radios_simple_voice_radio.options.quick_commands.tooltip")),
                                                serverConfig.isQuickCommandsEnabled(),
                                                serverConfig::setQuickCommands));
        }
}
