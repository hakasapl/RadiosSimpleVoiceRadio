package com.github.hakasapl.radiossimplevoiceradio.util;

import java.util.List;

import org.jspecify.annotations.Nullable;

import com.github.hakasapl.radiossimplevoiceradio.state.PersistentState;
import com.github.hakasapl.radiossimplevoiceradio.types.RadioStation;

import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.item.component.TooltipDisplay;

/**
 * What a radio disc is set to
 */
public record RadioDisc(String callsign, int range) {
    public static final int DEFAULT_RANGE = 32;
    public static final int MIN_RANGE = 1;
    public static final int MAX_RANGE = 256;

    // NBT keys
    private static final String TAG_CALLSIGN = "rsvr_callsign";
    private static final String TAG_RANGE = "rsvr_range";

    /**
     * The item data a radio disc is stored in, or null if the item is not a
     * music disc or has none. The data is immutable, so the same instance always
     * means the same disc.
     */
    @Nullable
    public static CustomData getData(ItemStack stack) {
        return stack.has(DataComponents.JUKEBOX_PLAYABLE) ? stack.get(DataComponents.CUSTOM_DATA) : null;
    }

    /**
     * Reads a radio disc, or null if the item is not one
     */
    @Nullable
    public static RadioDisc of(ItemStack stack) {
        final var data = getData(stack);
        if (data == null) {
            return null;
        }

        final var tag = data.copyTag();
        final var callsign = tag.getString(TAG_CALLSIGN).orElse("");
        if (callsign.isEmpty()) {
            return null;
        }

        // the item may not come from this mod's commands
        final int range = Math.clamp(tag.getInt(TAG_RANGE).orElse(DEFAULT_RANGE), MIN_RANGE, MAX_RANGE);
        return new RadioDisc(callsign, range);
    }

    public static boolean isRadioDisc(ItemStack stack) {
        return of(stack) != null;
    }

    /**
     * Whether the item is a radio disc whose station is not up. The client does
     * not know the stations of a remote server, there this is always false.
     */
    public static boolean isOffAir(ItemStack stack) {
        final var disc = PersistentState.getSingleton() == null ? null : of(stack);
        if (disc == null) {
            return false;
        }

        final var station = PersistentState.findStation(disc.callsign());
        return station == null || !station.isUp();
    }

    public static void burn(ItemStack stack, RadioStation station) {
        CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> {
            tag.putString(TAG_CALLSIGN, station.getCallsign());
            tag.remove(TAG_RANGE);
        });

        // replace any lore with the station callsign
        stack.set(DataComponents.LORE,
                new ItemLore(List.of(ChatUtil.tr("disc.lore.station", station.getCallsign()))));

        // this will hide the default audio track from the tooltip
        final var display = stack.getOrDefault(DataComponents.TOOLTIP_DISPLAY, TooltipDisplay.DEFAULT);
        stack.set(DataComponents.TOOLTIP_DISPLAY, display.withHidden(DataComponents.JUKEBOX_PLAYABLE, true));
    }

    public static void reset(ItemStack stack) {
        CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> {
            tag.remove(TAG_CALLSIGN);
            tag.remove(TAG_RANGE);
        });

        // back to the defaults of a regular disc
        stack.set(DataComponents.LORE, ItemLore.EMPTY);
        final var display = stack.getOrDefault(DataComponents.TOOLTIP_DISPLAY, TooltipDisplay.DEFAULT);
        stack.set(DataComponents.TOOLTIP_DISPLAY, display.withHidden(DataComponents.JUKEBOX_PLAYABLE, false));
    }

    public static void setRange(ItemStack stack, int range) {
        CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> tag.putInt(TAG_RANGE, range));
    }
}
