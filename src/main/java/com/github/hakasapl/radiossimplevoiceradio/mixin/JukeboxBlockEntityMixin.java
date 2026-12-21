package com.github.hakasapl.radiossimplevoiceradio.mixin;

import java.util.OptionalInt;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.github.hakasapl.radiossimplevoiceradio.state.DiscChannelManager;
import com.github.hakasapl.radiossimplevoiceradio.util.RadioDisc;

import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.JukeboxSong;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.JukeboxBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;

@Mixin(JukeboxBlockEntity.class)
public abstract class JukeboxBlockEntityMixin {

    @Inject(method = "tickWithRecord(Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/world/level/block/entity/JukeboxBlockEntity;)V", at = @At("TAIL"))
    private static void rsvr$onTickWithRecord(Level level, BlockPos pos, BlockState state, JukeboxBlockEntity jukebox,
            CallbackInfo ci) {
        onTickHandler(level, pos, jukebox);
    }

    @Inject(method = "tickWithoutRecord(Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/world/level/block/entity/JukeboxBlockEntity;)V", at = @At("TAIL"))
    private static void rsvr$onTickWithoutRecord(Level level, BlockPos pos, BlockState state,
            JukeboxBlockEntity jukebox,
            CallbackInfo ci) {
        onTickHandler(level, pos, jukebox);
    }

    private static void onTickHandler(Level level, BlockPos pos, JukeboxBlockEntity jukebox) {
        if (level.isClientSide() || !(level instanceof ServerLevel serverLevel)) {
            return;
        }

        DiscChannelManager.syncJukebox(serverLevel, pos, jukebox);

        final var disc = jukebox.getTheItem();
        if (!RadioDisc.isRadioDisc(disc)) {
            return;
        }

        final boolean onAir = DiscChannelManager.isOnAir(serverLevel.dimension(), pos);
        final var songPlayer = jukebox.getSongPlayer();
        if (onAir && !songPlayer.isPlaying()) {
            jukebox.tryForcePlaySong();
        } else if (!onAir && songPlayer.isPlaying()) {
            songPlayer.stop(serverLevel, jukebox.getBlockState());
        }
    }

    @Inject(method = "setTheItem", at = @At("TAIL"))
    private void rsvr$onItemChanged(ItemStack item, CallbackInfo ci) {
        final BlockEntity self = (BlockEntity) (Object) this;
        if (!(self.getLevel() instanceof ServerLevel serverLevel)) {
            return;
        }

        final JukeboxBlockEntity be = (JukeboxBlockEntity) self;
        DiscChannelManager.syncJukebox(serverLevel, be.getBlockPos(), be);
    }

    @Inject(method = "loadAdditional", at = @At("TAIL"))
    private void rsvr$onLoadAdditional(ValueInput input, CallbackInfo ci) {
        final BlockEntity self = (BlockEntity) (Object) this;
        if (!(self.getLevel() instanceof ServerLevel serverLevel)) {
            return;
        }

        final JukeboxBlockEntity jukebox = (JukeboxBlockEntity) self;
        final var disc = jukebox.getTheItem();
        if (!RadioDisc.isRadioDisc(disc)) {
            return;
        }

        DiscChannelManager.syncJukebox(serverLevel, jukebox.getBlockPos(), jukebox);

        final var songPlayer = jukebox.getSongPlayer();
        if (songPlayer.isPlaying()) {
            // song was restored normally
            return;
        }

        if (!DiscChannelManager.isOnAir(serverLevel.dimension(), jukebox.getBlockPos())) {
            return;
        }

        JukeboxSong.fromStack(disc).ifPresent(song -> songPlayer.setSongWithoutPlaying(song, 0L));
    }

    @Inject(method = "findNextPlaylistPosition", at = @At("HEAD"), cancellable = true)
    private static void rsvr$findNextPlaylistPosition(Container container, int start,
            CallbackInfoReturnable<OptionalInt> cir) {
        cir.setReturnValue(rsvr$findNextPlayablePosition(container, start));
    }

    private static OptionalInt rsvr$findNextPlayablePosition(Container container, int start) {
        final int size = container.getContainerSize();
        final int i = Math.clamp(start, -1, size);
        for (int j = 1; j <= size; j++) {
            final int k = (i + j) % size;
            final var stack = container.getItem(k);
            if (!stack.has(DataComponents.JUKEBOX_PLAYABLE)) {
                continue;
            }
            if (RadioDisc.isRadioDisc(stack) && !RadioDisc.isStationUp(stack)) {
                // radio disc whose station is down, skip it
                continue;
            }
            return OptionalInt.of(k);
        }
        return OptionalInt.empty();
    }
}