package com.github.hakasapl.radiossimplevoiceradio.cli;

import java.util.concurrent.CompletableFuture;

import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;

import net.minecraft.commands.suggestions.ServerOnlyCustomSuggestion;
import net.minecraft.commands.suggestions.SuggestionContext;
import net.minecraft.server.MinecraftServer;

import com.github.hakasapl.radiossimplevoiceradio.state.PersistentState;

public enum CallSignSuggestion implements ServerOnlyCustomSuggestion {
    ALL(false),
    UP(true);

    private final boolean upOnly;

    CallSignSuggestion(boolean upOnly) {
        this.upOnly = upOnly;
    }

    @Override
    public CompletableFuture<Suggestions> generate(MinecraftServer server,
            CommandContext<? extends SuggestionContext> context, SuggestionsBuilder builder) {
        final var pState = PersistentState.getSingleton();
        if (pState != null) {
            for (final var station : pState.getStations()) {
                if (!upOnly || station.isUp()) {
                    builder.suggest(station.getCallsign());
                }
            }
        }

        return builder.buildFuture();
    }
}
