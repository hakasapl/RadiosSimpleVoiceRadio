package com.github.hakasapl.radiossimplevoiceradio.mixin;

import javax.annotation.Nullable;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.github.hakasapl.radiossimplevoiceradio.state.DiscChannelManager;
import com.github.hakasapl.radiossimplevoiceradio.util.RadioDisc;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.world.item.JukeboxSong;
import net.minecraft.world.item.JukeboxSongPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;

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
    private void spawnMusicParticles(LevelAccessor level) {
    }

    @Inject(method = "play", at = @At("HEAD"), cancellable = true)
    private void rsvr$play(LevelAccessor level, Holder<JukeboxSong> songHolder, CallbackInfo ci) {
        if (!RadioDisc.isRadioDiscAt(level, blockPos)) {
            // if it's not a radio disk just do vanilla behavior
            return;
        }

        // mark song as started
        ci.cancel();
        this.song = songHolder;
        this.ticksSinceSongStarted = 0L;
        this.onSongChanged.notifyChange();
    }

    @Inject(method = "tick", at = @At("HEAD"), cancellable = true)
    private void rsvr$tick(LevelAccessor level, BlockState state, CallbackInfo ci) {
        if (!RadioDisc.isRadioDiscAt(level, blockPos)) {
            // if it's not a radio disk just do vanilla behavior
            return;
        }

        // show music particles, but only when statino is up
        ci.cancel();
        if (level instanceof Level mcLevel
                && DiscChannelManager.isOnAir(mcLevel.dimension(), blockPos)
                && ticksSinceSongStarted % JukeboxSongPlayer.PLAY_EVENT_INTERVAL_TICKS == 0) {
            level.gameEvent(GameEvent.JUKEBOX_PLAY, blockPos, GameEvent.Context.of(state));
            spawnMusicParticles(level);
        }

        final int songLengthTicks = (this.song == null) ? 0 : this.song.value().lengthInTicks();
        if (ticksSinceSongStarted >= songLengthTicks) {
            ticksSinceSongStarted = 0L;
        } else {
            ticksSinceSongStarted++;
        }
    }

    @Inject(method = "stop", at = @At("HEAD"), cancellable = true)
    private void rsvr$stop(LevelAccessor level, BlockState state, CallbackInfo ci) {
        if (this.song == null) {
            // nothing playing
            return;
        }

        final boolean onAir = level instanceof Level mcLevel
                && DiscChannelManager.isOnAir(mcLevel.dimension(), blockPos);
        if (!RadioDisc.isRadioDiscAt(level, blockPos) && !onAir) {
            // regular disk, vanilla behavior
            return;
        }

        ci.cancel();
        this.song = null;
        this.ticksSinceSongStarted = 0L;
        this.onSongChanged.notifyChange();
    }
}