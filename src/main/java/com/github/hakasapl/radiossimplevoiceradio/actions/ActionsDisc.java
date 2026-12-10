package com.github.hakasapl.radiossimplevoiceradio.actions;

import com.github.hakasapl.radiossimplevoiceradio.state.PersistentState;
import com.github.hakasapl.radiossimplevoiceradio.types.ActionState;
import com.github.hakasapl.radiossimplevoiceradio.types.RSVRPlayer;
import com.github.hakasapl.radiossimplevoiceradio.util.RadioDisc;

import net.minecraft.core.component.DataComponents;

public class ActionsDisc {
    /**
     * Burn a radio callsign on to the currently held disc
     * 
     * @param invokePlayer player who requested this action
     * @param callsign     callsign of radio station to burn on disc
     * @return ActionState about success
     */
    public static ActionState burnDisc(RSVRPlayer invokePlayer, String callsign) {
        final var player = invokePlayer.getPlayer();
        final var stack = (player == null) ? null : player.getMainHandItem();
        if (stack == null || stack.isEmpty() || !stack.has(DataComponents.JUKEBOX_PLAYABLE)) {
            return new ActionState("You need to be holding a music disc", 1);
        }

        final var station = PersistentState.getSingleton().getStation(callsign);
        if (station == null) {
            return new ActionState(String.format("Station %s does not exist", callsign), 1);
        }

        // Burn the disk! BURN IT WITH FIRE!!
        RadioDisc.burn(stack, station);
        return new ActionState(String.format("Callsign %s has been set onto the disc", callsign), 0);
    }

    /**
     * Reset a burned-in music disc back to stock
     * 
     * @param invokePlayer player who requested this action
     * @return ActionState about success
     */
    public static ActionState resetDisc(RSVRPlayer invokePlayer) {
        final var player = invokePlayer.getPlayer();
        final var stack = (player == null) ? null : player.getMainHandItem();
        if (stack == null || stack.isEmpty() || !stack.has(DataComponents.JUKEBOX_PLAYABLE)) {
            return new ActionState("You need to be holding a music disc", 1);
        }

        if (!RadioDisc.isRadioDisc(stack)) {
            return new ActionState("You are not holding a radio disc", 1);
        }

        RadioDisc.reset(stack);
        return new ActionState("Disk has been reset", 0);
    }

    /**
     * Reset a burned-in music disc back to stock
     * 
     * @param invokePlayer player who requested this action
     * @param range        range of disc (locational audio channel)
     * @return ActionState about success
     */
    public static ActionState rangeDisc(RSVRPlayer invokePlayer, int range) {
        final var player = invokePlayer.getPlayer();
        final var stack = (player == null) ? null : player.getMainHandItem();
        if (stack == null || stack.isEmpty() || !stack.has(DataComponents.JUKEBOX_PLAYABLE)) {
            return new ActionState("You need to be holding a music disc", 1);
        }

        if (!RadioDisc.isRadioDisc(stack)) {
            return new ActionState("You are not holding a radio disc", 1);
        }

        RadioDisc.setRange(stack, range);
        return new ActionState(String.format("Disc range set to %d", range), 0);
    }
}
