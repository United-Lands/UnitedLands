package org.unitedlands.unitedlands.commands.handlers.country.set;

import java.util.List;

import org.bukkit.command.CommandSender;
import org.unitedlands.annotations.UnitedSubCommand;
import org.unitedlands.unitedlands.classes.commandhandlers.CountryCommandHandler;
import org.unitedlands.unitedlands.utils.ColorUtils;
import org.unitedlands.unitedlands.classes.configs.UnitedLandsConfig;
import org.unitedlands.utils.United;

@UnitedSubCommand(
        parent = CmdCountrySet.class,
        name = "board",
        description = "Sets the country board",
        usage = "/country set board <Your message here...>",
        playerOnly = true,
        catchAll = true
)
public class CmdCountrySetBoard extends CountryCommandHandler {

    @Override
    public void handleCommand(CommandSender sender, String[] args) {

        if (args.length == 0) {
            sendUsage(sender);
            return;
        }

        var context = validate(sender, "country.setboard");
        if (context == null)
            return;

        String message;
        if (args[0].equalsIgnoreCase("EMPTY")) {
            context.country().setBoard(null);
            message = "player.country.setboard.cleared";
        } else {
            var board = String.join(" ", args);
            if (ColorUtils.containsFormattingCharacters(board)) {
                United.messenger().send(context.player(), "general-errors.illegal-characters", ColorUtils.escapeMiniMessage(board));
                return;
            }
            var maxLength = UnitedLandsConfig.get().general().maxBoardLength();
            if (board.length() > maxLength) {
                United.messenger().send(context.player(), "general-errors.text-too-long", String.valueOf(maxLength));
                return;
            }
            context.country().setBoard(board);
            message = "player.country.setboard.success";
        }

        context.country().saveAndRender();

        United.messenger().send(context.player(), message);
    }

    @Override
    public List<String> handleTab(CommandSender sender, String[] args) {
        return null;
    }

}
