package org.unitedlands.unitedlands.commands.handlers.admin.settlement.set;

import java.util.List;

import org.bukkit.command.CommandSender;
import org.unitedlands.annotations.UnitedSubCommand;
import org.unitedlands.unitedlands.classes.commandhandlers.AdminCommandHandler;
import org.unitedlands.unitedlands.managers.UnitedLandsDataManager;
import org.unitedlands.unitedlands.utils.ColorUtils;
import org.unitedlands.utils.United;

@UnitedSubCommand(
        parent = CmdAdminSettlementSet.class,
        name = "color",
        description = "Sets a settlement color",
        usage = "/ula settlement set color <settlement_name> <#hexcolor>",
        catchAll = true
)
public class CmdAdminSettlementSetColor extends AdminCommandHandler {

    @Override
    public void handleCommand(CommandSender sender, String[] args) {

        if (args.length != 2) {
            sendUsage(sender);
            return;
        }

        var settlement = getSettlement(sender, args[0]);
        if (settlement == null)
            return;

        if (!(args[1].length() == 7) || !ColorUtils.isValidHexColor(args[1])) {
            United.messenger().send(sender, "general-errors.wrong-color-format");
            return;
        }

        settlement.setFillColor(args[1] + "10");
        settlement.setStrokeColor(args[1]);
        settlement.saveAndRender();

        United.messenger().send(sender, "admin.settlement.setcolor.success", settlement.getCleanName(), args[1]);
    }

    @Override
    public List<String> handleTab(CommandSender sender, String[] args) {
        if (args.length == 1)
            return UnitedLandsDataManager.instance().getSettlementNames();
        return null;
    }

}
