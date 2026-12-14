package org.unitedlands.unitedlands.commands.handlers.admin.country.set;

import java.util.Arrays;
import java.util.List;

import org.bukkit.command.CommandSender;
import org.unitedlands.annotations.UnitedSubCommand;
import org.unitedlands.unitedlands.classes.commandhandlers.AdminCommandHandler;
import org.unitedlands.unitedlands.classes.configs.UnitedLandsConfig;
import org.unitedlands.unitedlands.managers.UnitedLandsDataManager;
import org.unitedlands.unitedlands.utils.ColorUtils;
import org.unitedlands.utils.United;

@UnitedSubCommand(
        parent = CmdAdminCountrySet.class,
        name = "board",
        description = "Sets or clears a country board",
        usage = "/ula country set board <country_name> <message|EMPTY>",
        catchAll = true
)
public class CmdAdminCountrySetBoard extends AdminCommandHandler {

    @Override
    public void handleCommand(CommandSender sender, String[] args) {

        if (args.length < 2) {
            sendUsage(sender);
            return;
        }

        var country = getCountry(sender, args[0]);
        if (country == null)
            return;

        if (args.length == 2 && args[1].equalsIgnoreCase("EMPTY")) {
            country.setBoard(null);
            country.saveAndRender();
            United.messenger().send(sender, "admin.country.setboard.cleared", country.getCleanName());
            return;
        }

        var board = String.join(" ", Arrays.copyOfRange(args, 1, args.length));
        if (ColorUtils.containsFormattingCharacters(board)) {
            United.messenger().send(sender, "general-errors.illegal-characters", ColorUtils.escapeMiniMessage(board));
            return;
        }
        var maxLength = UnitedLandsConfig.get().general().maxBoardLength();
        if (board.length() > maxLength) {
            United.messenger().send(sender, "general-errors.text-too-long", String.valueOf(maxLength));
            return;
        }

        country.setBoard(board);
        country.saveAndRender();

        United.messenger().send(sender, "admin.country.setboard.success", country.getCleanName());
    }

    @Override
    public List<String> handleTab(CommandSender sender, String[] args) {
        switch (args.length) {
            case 1:
                return UnitedLandsDataManager.instance().getCountryNames();
            case 2:
                return List.of("EMPTY");
            default:
                return null;
        }
    }

}
