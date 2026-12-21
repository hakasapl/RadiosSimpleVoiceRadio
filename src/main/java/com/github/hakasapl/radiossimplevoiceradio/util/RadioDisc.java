package com.github.hakasapl.radiossimplevoiceradio.util;

import java.util.List;

import com.github.hakasapl.radiossimplevoiceradio.state.PersistentState;
import com.github.hakasapl.radiossimplevoiceradio.types.RadioStation;

import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.entity.JukeboxBlockEntity;

public class RadioDisc {
    public static final int DEFAULT_RANGE = 32;

    // NBT keys
    private static final String TAG_CALLSIGN = "rsvr_callsign";
    private static final String TAG_RANGE = "rsvr_range";

    private static CompoundTag getCustomData(ItemStack stack) {
        final var data = stack.get(DataComponents.CUSTOM_DATA);
        return (data == null) ? new CompoundTag() : data.copyTag();
    }

    public static boolean isRadioDisc(CustomData customData) {
        if (customData == null || customData.isEmpty()) {
            return false;
        }

        final var tag = customData.copyTag();
        return tag.contains(TAG_CALLSIGN) && !tag.getString(TAG_CALLSIGN).isEmpty();
    }

    public static boolean isRadioDisc(ItemStack stack) {
        if (stack == null || stack.isEmpty() || !stack.has(DataComponents.JUKEBOX_PLAYABLE)) {
            return false;
        }

        final var tag = getCustomData(stack);
        return tag.contains(TAG_CALLSIGN) && !tag.getString(TAG_CALLSIGN).isEmpty();
    }

    public static String getCallsign(ItemStack stack) {
        final var tag = getCustomData(stack);
        if (!tag.contains(TAG_CALLSIGN)) {
            return null;
        }

        return tag.getString(TAG_CALLSIGN).get();
    }

    public static boolean isStationUp(ItemStack stack) {
        final var state = PersistentState.getSingleton();
        if (state == null) {
            // state not available (server still starting up); do not block playback
            return true;
        }

        final var station = state.getStation(getCallsign(stack));
        return station != null && station.isUp();
    }

    public static int getRange(ItemStack stack) {
        final var tag = getCustomData(stack);
        if (!tag.contains(TAG_RANGE)) {
            return DEFAULT_RANGE;
        }

        return tag.getInt(TAG_RANGE).get();
    }

    public static void reset(ItemStack stack) {
        CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> {
            tag.remove(TAG_CALLSIGN);
            tag.remove(TAG_RANGE);
        });

        // clear any lore that was burned onto the disc
        stack.remove(DataComponents.LORE);

        final var display = stack.getOrDefault(DataComponents.TOOLTIP_DISPLAY, TooltipDisplay.DEFAULT);
        final var updated = display.withHidden(DataComponents.JUKEBOX_PLAYABLE, false);
        if (updated.equals(TooltipDisplay.DEFAULT)) {
            stack.remove(DataComponents.TOOLTIP_DISPLAY);
        } else {
            stack.set(DataComponents.TOOLTIP_DISPLAY, updated);
        }
    }

    public static boolean isRadioDiscAt(LevelAccessor levelAccessor, BlockPos pos) {
        if (!(levelAccessor instanceof Level level)) {
            return false;
        }

        final var blockEntity = level.getBlockEntity(pos);
        return blockEntity instanceof JukeboxBlockEntity jukebox && isRadioDisc(jukebox.getTheItem());
    }

    public static void burn(ItemStack stack, RadioStation station) {
        if (stack == null || station == null) {
            return;
        }

        // reset it first
        reset(stack);

        CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> tag.putString(TAG_CALLSIGN, station.getCallsign()));

        // replace any lore with the station callsign
        stack.set(DataComponents.LORE,
                new ItemLore(List.of(Component.literal("Radio Station: " + station.getCallsign()))));

        // this will hide the default audio track from the tooltip
        final var display = stack.getOrDefault(DataComponents.TOOLTIP_DISPLAY, TooltipDisplay.DEFAULT);
        stack.set(DataComponents.TOOLTIP_DISPLAY, display.withHidden(DataComponents.JUKEBOX_PLAYABLE, true));
    }

    public static int setRange(ItemStack stack, int range) {
        final var clampedRange = Math.clamp(range, 1, 256);
        CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> tag.putInt(TAG_RANGE, clampedRange));

        return clampedRange;
    }
}
