package com.github.hakasapl.radiossimplevoiceradio.mixin;

import com.github.hakasapl.radiossimplevoiceradio.state.DiscChannelManager;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.JukeboxBlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(BlockEntity.class)
public abstract class BlockEntityMixin {
    @Shadow
    protected Level level;

    @Inject(method = "setRemoved", at = @At("HEAD"))
    private void rsvr$onSetRemoved(CallbackInfo ci) {
        final BlockEntity self = (BlockEntity) (Object) this;
        if (!(self instanceof JukeboxBlockEntity jukebox) || level == null || level.isClientSide()) {
            return;
        }

        // unload channels at chunk unload
        DiscChannelManager.removeChannel(level.dimension(), jukebox.getBlockPos());
    }
}