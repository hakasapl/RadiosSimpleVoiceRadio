package com.github.hakasapl.radiossimplevoiceradio.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.OptionInstance;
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
                final RadioClientConfig config = RadioClientConfig.get();
                list.addSmall(
                                OptionInstance.createBoolean("radios_simple_voice_radio.options.show_host_icon",
                                                config.isShowIconWhenHosting(),
                                                config::setShowIconWhenHosting),
                                OptionInstance.createBoolean("radios_simple_voice_radio.options.show_tuned_icon",
                                                config.isShowIconWhenTunedIn(),
                                                config::setShowIconWhenTunedIn));
        }
}
