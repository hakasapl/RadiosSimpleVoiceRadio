package com.github.hakasapl.radiossimplevoiceradio.actions;

import java.util.function.Function;

import com.github.hakasapl.radiossimplevoiceradio.state.PersistentState;
import com.github.hakasapl.radiossimplevoiceradio.types.ActionResult;
import com.github.hakasapl.radiossimplevoiceradio.types.RSVRPlayer;
import com.github.hakasapl.radiossimplevoiceradio.util.RadioDisc;

import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemStack;

/**
 * Actions on the disc in the player's main hand
 */
public final class ActionsDisc {
    private ActionsDisc() {
    }

    /**
     * Burn a station onto a music disc
     */
    public static ActionResult burnDisc(RSVRPlayer player, String callsign) {
        return withHeldDisc(player, disc -> {
            if (RadioDisc.isRadioDisc(disc)) {
                return ActionResult.fail("disc.burn_already_burned");
            }

            final var station = PersistentState.findStation(callsign);
            if (station == null) {
                return ActionResult.fail("error.station_missing", callsign);
            }

            // Burn the disk! BURN IT WITH FIRE!!
            RadioDisc.burn(disc, station);
            return ActionResult.ok("disc.burn_success", station.getCallsign());
        });
    }

    /**
     * Turn a radio disc back into a regular music disc
     */
    public static ActionResult resetDisc(RSVRPlayer player) {
        return withHeldDisc(player, disc -> {
            if (!RadioDisc.isRadioDisc(disc)) {
                return ActionResult.fail("disc.not_radio_disc");
            }

            RadioDisc.reset(disc);
            return ActionResult.ok("disc.reset_success");
        });
    }

    /**
     * Set how far a radio disc can be heard, in blocks
     */
    public static ActionResult rangeDisc(RSVRPlayer player, int range) {
        return withHeldDisc(player, disc -> {
            if (!RadioDisc.isRadioDisc(disc)) {
                return ActionResult.fail("disc.not_radio_disc");
            }

            RadioDisc.setRange(disc, range);
            return ActionResult.ok("disc.range_success", range);
        });
    }

    private static ActionResult withHeldDisc(RSVRPlayer player, Function<ItemStack, ActionResult> action) {
        final var mcPlayer = player.getPlayer();
        final var stack = mcPlayer == null ? ItemStack.EMPTY : mcPlayer.getMainHandItem();
        return stack.has(DataComponents.JUKEBOX_PLAYABLE) ? action.apply(stack)
                : ActionResult.fail("disc.not_music_disc");
    }
}
