package com.github.hakasapl.radiossimplevoiceradio.mixin;

import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.github.hakasapl.radiossimplevoiceradio.types.RadioJukebox;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.JukeboxSong;
import net.minecraft.world.item.JukeboxSongPlayer;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.LevelEvent;
import net.minecraft.world.level.block.state.BlockState;

@Mixin(JukeboxSongPlayer.class)
public abstract class JukeboxSongPlayerMixin {

    @Shadow
    @Final
    private BlockPos blockPos;

    @Shadow
    public abstract void stop(LevelAccessor level, @Nullable BlockState state);

    // a radio disc only plays while its station is up
    @Inject(method = "play", at = @At("HEAD"), cancellable = true)
    private void rsvr$skipOffAirDisc(LevelAccessor level, Holder<JukeboxSong> song, CallbackInfo ci) {
        final var radio = rsvr$getRadio(level);
        if (radio != null && !radio.update() && radio.hasRadioDisc()) {
            // the disc may have replaced one that was playing
            this.stop(level, level.getBlockState(blockPos));
            ci.cancel();
        }
    }

    // the clients must not play the song that is on a radio disc, only stop the
    // one it may have replaced
    @WrapOperation(method = "play", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/LevelAccessor;levelEvent(Lnet/minecraft/world/entity/Entity;ILnet/minecraft/core/BlockPos;I)V"))
    private void rsvr$muteRadioDisc(LevelAccessor level, @Nullable Entity source, int event, BlockPos pos, int songId,
            Operation<Void> original) {
        final var radio = rsvr$getRadio(level);
        if (radio != null && radio.hasRadioDisc()) {
            original.call(level, source, LevelEvent.SOUND_STOP_JUKEBOX_SONG, pos, 0);
        } else {
            original.call(level, source, event, pos, songId);
        }
    }

    // a radio disc does not end with the song that is on it
    @ModifyExpressionValue(method = "tick", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/JukeboxSong;hasFinished(J)Z"))
    private boolean rsvr$keepRadioPlaying(boolean finished, @Local(argsOnly = true) LevelAccessor level) {
        if (!finished) {
            return false;
        }

        final var radio = rsvr$getRadio(level);
        return radio == null || !radio.hasRadioDisc();
    }

    @Unique
    @Nullable
    private RadioJukebox rsvr$getRadio(LevelAccessor level) {
        return level instanceof ServerLevel && level.getBlockEntity(blockPos) instanceof RadioJukebox.Holder holder
                ? holder.rsvr$getRadio()
                : null;
    }
}
