package com.github.hakasapl.radiossimplevoiceradio.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.github.hakasapl.radiossimplevoiceradio.state.DiscChannelManager;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.JukeboxBlockEntity;
import net.minecraft.world.level.block.state.BlockState;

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
}