package com.github.hakasapl.radiossimplevoiceradio.mixin;

import com.github.hakasapl.radiossimplevoiceradio.RadiosSimpleVoiceRadio;
import net.minecraft.client.gui.screens.TitleScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(TitleScreen.class)
public class ExampleMixin {

    @Inject(at = @At("HEAD"), method = "init")
    private void init(CallbackInfo info) {
        RadiosSimpleVoiceRadio.LOGGER.info("Example mixin");
    }

}
