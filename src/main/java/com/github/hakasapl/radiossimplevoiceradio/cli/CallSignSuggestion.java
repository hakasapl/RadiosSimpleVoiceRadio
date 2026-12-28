package com.github.hakasapl.radiossimplevoiceradio.cli;

import java.util.concurrent.CompletableFuture;
import java.util.function.BiPredicate;

import org.jspecify.annotations.Nullable;

import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;

import net.minecraft.commands.suggestions.ServerOnlyCustomSuggestion;
import net.minecraft.commands.suggestions.SuggestionContext;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.entity.Entity;

import com.github.hakasapl.radiossimplevoiceradio.state.PersistentState;
import com.github.hakasapl.radiossimplevoiceradio.types.RadioStation;

public enum CallSignSuggestion implements ServerOnlyCustomSuggestion {
    ALL((station, entity) -> true),
    UP((station, entity) -> station.isUp()),
    // the stations of the player who is typing
    OWN((station, entity) -> entity != null && station.isOwner(entity.getUUID()));

    private final BiPredicate<RadioStation, @Nullable Entity> filter;

    CallSignSuggestion(BiPredicate<RadioStation, @Nullable Entity> filter) {
        this.filter = filter;
    }

    @Override
    public CompletableFuture<Suggestions> generate(MinecraftServer server,
            CommandContext<? extends SuggestionContext> context, SuggestionsBuilder builder) {
        final var entity = context.getSource().entity();
        return SuggestionContext.suggest(PersistentState.getStations().stream()
                .filter(station -> filter.test(station, entity))
                .map(RadioStation::getCallsign), builder);
    }
}
