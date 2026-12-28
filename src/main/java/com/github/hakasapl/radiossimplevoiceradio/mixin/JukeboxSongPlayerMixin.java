package com.github.hakasapl.radiossimplevoiceradio.mixin;

import javax.annotation.Nullable;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.github.hakasapl.radiossimplevoiceradio.types.RadioJukebox;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.JukeboxSong;
import net.minecraft.world.item.JukeboxSongPlayer;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.LevelEvent;
import net.minecraft.world.level.block.state.BlockState;

@Mixin(JukeboxSongPlayer.class)
public abstract class JukeboxSongPlayerMixin {

    @Shadow
    @Nullable
    private Holder<JukeboxSong> song;

    @Shadow
    private long ticksSinceSongStarted;

    @Shadow
    @Final
    private JukeboxSongPlayer.OnSongChanged onSongChanged;

    @Shadow
    @Final
    private BlockPos blockPos;

    @Shadow
    public abstract void stop(LevelAccessor level, @Nullable BlockState state);

    // a radio disc counts as playing while its station is up, but the clients
    // must not play the song that is on it
    @Inject(method = "play", at = @At("HEAD"), cancellable = true)
    private void rsvr$play(LevelAccessor level, Holder<JukeboxSong> songHolder, CallbackInfo ci) {
        final var radio = rsvr$getRadio(level);
        if (radio == null) {
            return;
        }

        final boolean onAir = radio.update();
        if (!radio.hasRadioDisc()) {
            return;
        }

        ci.cancel();
        if (!onAir) {
            // does nothing if nothing was playing
            this.stop(level, level.getBlockState(blockPos));
            return;
        }

        if (this.song != null) {
            // the disc replaced one that is still playing on the clients
            level.levelEvent(LevelEvent.SOUND_STOP_JUKEBOX_SONG, blockPos, 0);
        }
        this.song = songHolder;
        this.ticksSinceSongStarted = 0L;
        this.onSongChanged.notifyChange();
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
