package com.github.hakasapl.radiossimplevoiceradio.actions;

import com.github.hakasapl.radiossimplevoiceradio.state.PersistentState;
import com.github.hakasapl.radiossimplevoiceradio.types.ActionResult;
import com.github.hakasapl.radiossimplevoiceradio.types.RSVRPlayer;
import com.github.hakasapl.radiossimplevoiceradio.util.RadioDisc;

import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;

public class ActionsDisc {
    /**
     * Burn a radio callsign on to the currently held disc
     * 
     * @param invokePlayer player who requested this action
     * @param callsign     callsign of radio station to burn on disc
     * @return ActionState about success
     */
    public static ActionResult burnDisc(RSVRPlayer invokePlayer, String callsign) {
        final var player = invokePlayer.getPlayer();
        final var stack = (player == null) ? null : player.getMainHandItem();
        if (stack == null || stack.isEmpty() || !stack.has(DataComponents.JUKEBOX_PLAYABLE)) {
            return new ActionResult(Component.translatable("radios_simple_voice_radio.disc.not_music_disc"), 1);
        }

        if (RadioDisc.isRadioDisc(stack)) {
            // already a radio disk
            return new ActionResult(
                    Component.translatable("radios_simple_voice_radio.disc.burn_already_burned"), 1);
        }

        final var pState = PersistentState.getSingleton();
        if (pState == null) {
            return new ActionResult(Component.translatable("radios_simple_voice_radio.error.no_persistent_state"), 1);
        }

        final var station = pState.getStation(callsign);
        if (station == null) {
            return new ActionResult(Component.translatable("radios_simple_voice_radio.error.station_missing", callsign),
                    1);
        }

        // Burn the disk! BURN IT WITH FIRE!!
        RadioDisc.burn(stack, station);
        return new ActionResult(Component.translatable("radios_simple_voice_radio.disc.burn_success", callsign), 0);
    }

    /**
     * Reset a burned-in music disc back to stock
     * 
     * @param invokePlayer player who requested this action
     * @return ActionState about success
     */
    public static ActionResult resetDisc(RSVRPlayer invokePlayer) {
        final var player = invokePlayer.getPlayer();
        final var stack = (player == null) ? null : player.getMainHandItem();
        if (stack == null || stack.isEmpty() || !stack.has(DataComponents.JUKEBOX_PLAYABLE)) {
            return new ActionResult(Component.translatable("radios_simple_voice_radio.disc.not_music_disc"), 1);
        }

        if (!RadioDisc.isRadioDisc(stack)) {
            return new ActionResult(Component.translatable("radios_simple_voice_radio.disc.not_radio_disc"), 1);
        }

        RadioDisc.reset(stack);
        return new ActionResult(Component.translatable("radios_simple_voice_radio.disc.reset_success"), 0);
    }

    /**
     * Reset a burned-in music disc back to stock
     * 
     * @param invokePlayer player who requested this action
     * @param range        range of disc (locational audio channel)
     * @return ActionState about success
     */
    public static ActionResult rangeDisc(RSVRPlayer invokePlayer, int range) {
        final var player = invokePlayer.getPlayer();
        final var stack = (player == null) ? null : player.getMainHandItem();
        if (stack == null || stack.isEmpty() || !stack.has(DataComponents.JUKEBOX_PLAYABLE)) {
            return new ActionResult(Component.translatable("radios_simple_voice_radio.disc.not_music_disc"), 1);
        }

        if (!RadioDisc.isRadioDisc(stack)) {
            return new ActionResult(Component.translatable("radios_simple_voice_radio.disc.not_radio_disc"), 1);
        }

        final var newRange = RadioDisc.setRange(stack, range);
        return new ActionResult(Component.translatable("radios_simple_voice_radio.disc.range_success", newRange), 0);
    }
}
