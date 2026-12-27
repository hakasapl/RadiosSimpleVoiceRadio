package com.github.hakasapl.radiossimplevoiceradio.cli;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.StringArgument;

import com.github.hakasapl.radiossimplevoiceradio.actions.ActionsCall;
import com.github.hakasapl.radiossimplevoiceradio.actions.ActionsStation;
import com.github.hakasapl.radiossimplevoiceradio.actions.ActionsText;
import com.github.hakasapl.radiossimplevoiceradio.actions.ActionsTune;
import com.github.hakasapl.radiossimplevoiceradio.cfg.RadiosSimpleVoiceRadioConfig;

/**
 * Quick command aliases that run the same actions as the longer /radio
 * commands:
 * <ul>
 * <li>{@code /radiolist} - {@code /radio station list up}</li>
 * <li>{@code /tunein <callsign>} - {@code /radio tune start <callsign>}</li>
 * <li>{@code /tuneout} - {@code /radio tune end}</li>
 * <li>{@code /callin <callsign>} - {@code /radio call start <callsign>}</li>
 * <li>{@code /callout} - {@code /radio call end}</li>
 * <li>{@code /textin <message>} - {@code /radio text <message>}</li>
 * <li>{@code /textstation <callsign> <message>} -
 * {@code /radio textstation <callsign> <message>}</li>
 * </ul>
 * These are optional and only registered when enabled in the server config
 * (default: enabled).
 */
public class CLIQuick {
    private static final LiteralArgumentBuilder<CommandSourceStack> CMD_RADIOLIST = Commands
            .literal("radiolist");
    private static final LiteralArgumentBuilder<CommandSourceStack> CMD_TUNEIN = Commands
            .literal("tunein");
    private static final LiteralArgumentBuilder<CommandSourceStack> CMD_TUNEOUT = Commands
            .literal("tuneout");
    private static final LiteralArgumentBuilder<CommandSourceStack> CMD_CALLIN = Commands
            .literal("callin");
    private static final LiteralArgumentBuilder<CommandSourceStack> CMD_CALLOUT = Commands
            .literal("callout");
    private static final LiteralArgumentBuilder<CommandSourceStack> CMD_TEXTIN = Commands
            .literal("textin");
    private static final LiteralArgumentBuilder<CommandSourceStack> CMD_TEXTSTATION = Commands
            .literal("textstation");

    public static void registerCommands(CommandDispatcher<CommandSourceStack> dispatcher) {
        // quick commands are optional, enabled by default in the server config
        if (!RadiosSimpleVoiceRadioConfig.get().isQuickCommandsEnabled()) {
            return;
        }

        // CMD: radiolist (alias for radio station list up)
        var cmdRadioList = CMD_RADIOLIST.executes(context -> {
            final var player = CLICommon.getRSVRPlayerOrFail(context);
            if (player == null) {
                return -1;
            }

            return ActionsStation.stationList(true).printToConsole(context.getSource());
        });
        dispatcher.register(cmdRadioList);

        // CMD: tunein <callsign> (alias for radio tune start <callsign>)
        var cmdTuneIn = CMD_TUNEIN.then(Commands.argument("callsign", StringArgument.string())
                .suggests(CLICommon.CALLSIGN_SUGGESTIONS_UP).executes(context -> {
                    final var player = CLICommon.getRSVRPlayerOrFail(context);
                    if (player == null) {
                        return -1;
                    }

                    final var callsign = StringArgument.getString(context, "callsign");
                    return ActionsTune.tuneIn(player, callsign).printToConsole(context.getSource());
                }));
        dispatcher.register(cmdTuneIn);

        // CMD: tuneout (alias for radio tune end)
        var cmdTuneOut = CMD_TUNEOUT.executes(context -> {
            final var player = CLICommon.getRSVRPlayerOrFail(context);
            if (player == null) {
                return -1;
            }

            return ActionsTune.tuneOut(player).printToConsole(context.getSource());
        });
        dispatcher.register(cmdTuneOut);

        // CMD: callin <callsign> (alias for radio call start <callsign>)
        var cmdCallIn = CMD_CALLIN.then(Commands.argument("callsign", StringArgument.string())
                .suggests(CLICommon.CALLSIGN_SUGGESTIONS_UP).executes(context -> {
                    final var player = CLICommon.getRSVRPlayerOrFail(context);
                    if (player == null) {
                        return -1;
                    }

                    final var callsign = StringArgument.getString(context, "callsign");
                    return ActionsCall.callIn(player, callsign).printToConsole(context.getSource());
                }));
        dispatcher.register(cmdCallIn);

        // CMD: callout (alias for radio call end)
        var cmdCallOut = CMD_CALLOUT.executes(context -> {
            final var player = CLICommon.getRSVRPlayerOrFail(context);
            if (player == null) {
                return -1;
            }

            return ActionsCall.callOut(player).printToConsole(context.getSource());
        });
        dispatcher.register(cmdCallOut);

        // CMD: textin <message> (alias for radio text <message>)
        var cmdTextIn = CMD_TEXTIN.then(Commands.argument("message", StringArgument.greedyString())
                .executes(context -> {
                    final var player = CLICommon.getRSVRPlayerOrFail(context);
                    if (player == null) {
                        return -1;
                    }

                    final var message = StringArgument.getString(context, "message");
                    return ActionsText.textIn(player, message).printToConsole(context.getSource());
                }));
        dispatcher.register(cmdTextIn);

        // CMD: textstation <callsign> <message> (alias for radio textstation <callsign>
        // <message>)
        var cmdTextStation = CMD_TEXTSTATION.then(Commands.argument("callsign", StringArgument.string())
                .suggests(CLICommon.CALLSIGN_SUGGESTIONS_UP)
                .then(Commands.argument("message", StringArgument.greedyString()).executes(context -> {
                    final var player = CLICommon.getRSVRPlayerOrFail(context);
                    if (player == null) {
                        return -1;
                    }

                    final var callsign = StringArgument.getString(context, "callsign");
                    final var message = StringArgument.getString(context, "message");
                    return ActionsText.textIn(player, message, callsign).printToConsole(context.getSource());
                })));
        dispatcher.register(cmdTextStation);
    }
}
