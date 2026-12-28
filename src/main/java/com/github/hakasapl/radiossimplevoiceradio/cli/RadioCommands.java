package com.github.hakasapl.radiossimplevoiceradio.cli;

import static net.minecraft.commands.Commands.argument;
import static net.minecraft.commands.Commands.literal;

import java.util.Collection;
import java.util.function.BiFunction;
import java.util.function.Function;

import com.github.hakasapl.radiossimplevoiceradio.actions.ActionsCall;
import com.github.hakasapl.radiossimplevoiceradio.actions.ActionsDisc;
import com.github.hakasapl.radiossimplevoiceradio.actions.ActionsStation;
import com.github.hakasapl.radiossimplevoiceradio.actions.ActionsText;
import com.github.hakasapl.radiossimplevoiceradio.actions.ActionsTune;
import com.github.hakasapl.radiossimplevoiceradio.cfg.RadiosSimpleVoiceRadioConfig;
import com.github.hakasapl.radiossimplevoiceradio.state.PlayerList;
import com.github.hakasapl.radiossimplevoiceradio.types.ActionResult;
import com.github.hakasapl.radiossimplevoiceradio.types.RSVRPlayer;
import com.github.hakasapl.radiossimplevoiceradio.types.RadioStation;
import com.github.hakasapl.radiossimplevoiceradio.util.RadioDisc;
import com.mojang.brigadier.Command;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.commands.arguments.IntegerArgument;
import net.minecraft.commands.arguments.StringArgument;
import net.minecraft.commands.arguments.selector.EntitySelector;
import net.minecraft.commands.suggestions.SuggestionContext;
import net.minecraft.commands.suggestions.SuggestionProviders;
import net.minecraft.server.level.ServerPlayer;

public final class RadioCommands {
    @FunctionalInterface
    private interface PlayerAction {
        ActionResult run(RSVRPlayer player, CommandContext<CommandSourceStack> context) throws CommandSyntaxException;
    }

    // the commands that also have a quick alias
    private static final Command<CommandSourceStack> LIST_UP = context -> ActionsStation.stationList(true)
            .sendTo(context.getSource());
    private static final Command<CommandSourceStack> TUNE_IN = asPlayer(
            (player, context) -> ActionsTune.tuneIn(player, getCallsign(context)));
    private static final Command<CommandSourceStack> TUNE_OUT = asPlayer(
            (player, context) -> ActionsTune.tuneOut(player));
    private static final Command<CommandSourceStack> CALL_IN = asPlayer(
            (player, context) -> ActionsCall.callIn(player, getCallsign(context)));
    private static final Command<CommandSourceStack> CALL_OUT = asPlayer(
            (player, context) -> ActionsCall.callOut(player));
    private static final Command<CommandSourceStack> TEXT = asPlayer(
            (player, context) -> ActionsText.textIn(player, getMessage(context)));
    private static final Command<CommandSourceStack> TEXT_STATION = asPlayer(
            (player, context) -> ActionsText.textIn(player, getMessage(context), getCallsign(context)));

    private RadioCommands() {
    }

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(literal("radio")
                .then(literal("station")
                        .then(literal("list")
                                .executes(context -> ActionsStation.stationList(false).sendTo(context.getSource()))
                                .then(literal("up").executes(LIST_UP)))
                        .then(literal("add").then(argument("callsign", StringArgument.string())
                                .executes(asPlayer((player, context) -> ActionsStation.stationAdd(player,
                                        getCallsign(context))))))
                        .then(literal("del").then(callsign(CallSignSuggestion.OWN)
                                .executes(asPlayer((player, context) -> ActionsStation.stationDel(player,
                                        getCallsign(context))))))
                        .then(literal("up").then(callsign(CallSignSuggestion.OWN)
                                .executes(asPlayer((player, context) -> ActionsStation.stationUp(player,
                                        getCallsign(context))))))
                        .then(literal("down").then(callsign(CallSignSuggestion.OWN)
                                .executes(asPlayer((player, context) -> ActionsStation.stationDown(player,
                                        getCallsign(context)))))))
                .then(literal("tune")
                        .then(literal("start").then(callsign(CallSignSuggestion.UP).executes(TUNE_IN)))
                        .then(literal("end").executes(TUNE_OUT)))
                .then(literal("call")
                        .then(literal("start")
                                .executes(asPlayer((player, context) -> ActionsCall.callIn(player)))
                                .then(callsign(CallSignSuggestion.UP).executes(CALL_IN)))
                        .then(literal("end")
                                .executes(CALL_OUT)
                                .then(caller(RadioStation::getCallers).executes(onTarget(ActionsCall::callOut))))
                        .then(literal("accept").then(caller(RadioStation::getPendingCallers)
                                .executes(onTarget(ActionsCall::callAccept))))
                        .then(literal("deny").then(caller(RadioStation::getPendingCallers)
                                .executes(onTarget(ActionsCall::callDeny))))
                        .then(literal("list")
                                .executes(asPlayer((player, context) -> ActionsCall.callList(player))))
                        .then(literal("pending")
                                .executes(asPlayer((player, context) -> ActionsCall.callPendingList(player)))))
                .then(literal("text").then(message().executes(TEXT)))
                .then(literal("textstation").then(callsign(CallSignSuggestion.UP)
                        .then(message().executes(TEXT_STATION))))
                .then(literal("disc")
                        .then(literal("set").then(callsign(CallSignSuggestion.ALL)
                                .executes(asPlayer((player, context) -> ActionsDisc.burnDisc(player,
                                        getCallsign(context))))))
                        .then(literal("reset")
                                .executes(asPlayer((player, context) -> ActionsDisc.resetDisc(player))))
                        .then(literal("range").then(argument("range",
                                IntegerArgument.integer(RadioDisc.MIN_RANGE, RadioDisc.MAX_RANGE))
                                .executes(asPlayer((player, context) -> ActionsDisc.rangeDisc(player,
                                        IntegerArgument.getInteger(context, "range"))))))));

        // short aliases, which the server config can turn off
        if (RadiosSimpleVoiceRadioConfig.get().isQuickCommandsEnabled()) {
            dispatcher.register(literal("radiolist").executes(LIST_UP));
            dispatcher.register(literal("tunein").then(callsign(CallSignSuggestion.UP).executes(TUNE_IN)));
            dispatcher.register(literal("tuneout").executes(TUNE_OUT));
            dispatcher.register(literal("callin").then(callsign(CallSignSuggestion.UP).executes(CALL_IN)));
            dispatcher.register(literal("callout").executes(CALL_OUT));
            dispatcher.register(literal("textin").then(message().executes(TEXT)));
            dispatcher.register(literal("textstation").then(callsign(CallSignSuggestion.UP)
                    .then(message().executes(TEXT_STATION))));
        }
    }

    /**
     * A command for players with a voice chat connection
     */
    private static Command<CommandSourceStack> asPlayer(PlayerAction action) {
        return context -> {
            final var mcPlayer = context.getSource().getPlayer();
            if (mcPlayer == null) {
                return ActionResult.fail("error.player_only").sendTo(context.getSource());
            }

            final var player = PlayerList.get(mcPlayer);
            final var result = player == null ? ActionResult.fail("error.no_voicechat") : action.run(player, context);
            return result.sendTo(context.getSource());
        };
    }

    /**
     * A command on another player, who is null if they are not connected
     * to the voice chat
     */
    private static Command<CommandSourceStack> onTarget(BiFunction<RSVRPlayer, RSVRPlayer, ActionResult> action) {
        return asPlayer((player, context) -> action.apply(player,
                PlayerList.get(EntityArgument.getPlayer(context, "player"))));
    }

    private static RequiredArgumentBuilder<CommandSourceStack, String> callsign(CallSignSuggestion suggestions) {
        return argument("callsign", StringArgument.string()).suggests(SuggestionProviders.serverOnly(suggestions));
    }

    private static String getCallsign(CommandContext<CommandSourceStack> context) {
        return StringArgument.getString(context, "callsign");
    }

    private static RequiredArgumentBuilder<CommandSourceStack, String> message() {
        return argument("message", StringArgument.greedyString());
    }

    private static String getMessage(CommandContext<CommandSourceStack> context) {
        return StringArgument.getString(context, "message");
    }

    /**
     * A player argument that suggests callers of the station the player is
     * hosting
     */
    private static RequiredArgumentBuilder<CommandSourceStack, EntitySelector> caller(
            Function<RadioStation, Collection<RSVRPlayer>> callers) {
        return argument("player", EntityArgument.player())
                .suggests(SuggestionProviders.serverOnly((server, context, builder) -> {
                    final var host = context.getSource().entity() instanceof ServerPlayer player
                            ? PlayerList.get(player)
                            : null;
                    final var station = host == null ? null : host.getHostedStation();
                    return station == null
                            ? builder.buildFuture()
                            : SuggestionContext.suggest(callers.apply(station).stream().map(RSVRPlayer::getUsername),
                                    builder);
                }));
    }
}
