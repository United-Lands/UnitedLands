package org.unitedlands.unitedlands.commands.handlers.admin.settlement.set;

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
        parent = CmdAdminSettlementSet.class,
        name = "board",
        description = "Sets or clears a settlement board",
        usage = "/ula settlement set board <settlement_name> <message|EMPTY>",
        catchAll = true
)
public class CmdAdminSettlementSetBoard extends AdminCommandHandler {

    @Override
    public void handleCommand(CommandSender sender, String[] args) {

        if (args.length < 2) {
            sendUsage(sender);
            return;
        }

        var settlement = getSettlement(sender, args[0]);
        if (settlement == null)
            return;

        if (args.length == 2 && args[1].equalsIgnoreCase("EMPTY")) {
            settlement.setTownBoard(null);
            settlement.saveAndRender();
            United.messenger().send(sender, "admin.settlement.setboard.cleared", settlement.getCleanName());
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

        settlement.setTownBoard(board);
        settlement.saveAndRender();

        United.messenger().send(sender, "admin.settlement.setboard.success", settlement.getCleanName());
    }

    @Override
    public List<String> handleTab(CommandSender sender, String[] args) {
        switch (args.length) {
            case 1:
                return UnitedLandsDataManager.instance().getSettlementNames();
            case 2:
                return List.of("EMPTY");
            default:
                return null;
        }
    }

}
