package com.github.hakasapl.radiossimplevoiceradio.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.github.hakasapl.radiossimplevoiceradio.types.RadioJukebox;
import com.github.hakasapl.radiossimplevoiceradio.util.RadioDisc;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.JukeboxBlockEntity;
import net.minecraft.world.level.block.state.BlockState;

@Mixin(JukeboxBlockEntity.class)
public abstract class JukeboxBlockEntityMixin implements RadioJukebox.Holder {

    @Unique
    private final RadioJukebox rsvr$radio = new RadioJukebox((JukeboxBlockEntity) (Object) this);

    @Override
    public RadioJukebox rsvr$getRadio() {
        return rsvr$radio;
    }

    // broken or unloaded
    @Inject(method = "setRemoved", at = @At("HEAD"))
    private void rsvr$onSetRemoved(CallbackInfo ci) {
        rsvr$radio.turnOff();
    }

    // an empty jukebox does not tick, so removing the disc is handled here
    @Inject(method = "setTheItem", at = @At("TAIL"))
    private void rsvr$onItemChanged(ItemStack item, CallbackInfo ci) {
        rsvr$radio.update();
    }

    // a radio disc plays exactly while its station is up
    @Inject(method = "tickWithRecord", at = @At("HEAD"))
    private static void rsvr$onTickWithRecord(Level level, BlockPos pos, BlockState state, JukeboxBlockEntity jukebox,
            CallbackInfo ci) {
        if (!(level instanceof ServerLevel)) {
            return;
        }

        final var radio = ((RadioJukebox.Holder) jukebox).rsvr$getRadio();
        final boolean onAir = radio.update();
        final var songPlayer = jukebox.getSongPlayer();
        if (!radio.hasRadioDisc() || onAir == songPlayer.isPlaying()) {
            return;
        }

        if (onAir) {
            jukebox.tryForcePlaySong();
        } else {
            songPlayer.stop(level, state);
        }
    }

    // a playlist skips radio discs whose station is down
    @WrapOperation(method = "findNextPlaylistPosition", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/block/entity/JukeboxBlockEntity;isMusicDisc(Lnet/minecraft/world/item/ItemStack;)Z"))
    private static boolean rsvr$skipOffAirDiscs(ItemStack stack, Operation<Boolean> original) {
        return original.call(stack) && !RadioDisc.isOffAir(stack);
    }
}
