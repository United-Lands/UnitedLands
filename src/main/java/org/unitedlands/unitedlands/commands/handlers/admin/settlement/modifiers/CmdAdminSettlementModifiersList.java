package org.unitedlands.unitedlands.commands.handlers.admin.settlement.modifiers;

import java.util.List;

import org.bukkit.command.CommandSender;
import org.unitedlands.annotations.UnitedSubCommand;
import org.unitedlands.unitedlands.classes.commandhandlers.AdminCommandHandler;
import org.unitedlands.unitedlands.managers.UnitedLandsDataManager;

@UnitedSubCommand(
        parent = CmdAdminSettlementModifiers.class,
        name = "list",
        description = "Lists all settlement modifiers",
        usage = "/ula settlement modifiers list <settlement_name>"
)

public class CmdAdminSettlementModifiersList extends AdminCommandHandler {

    @Override
    public List<String> handleTab(CommandSender semder, String[] args) {
        if (args.length == 1) {
            return UnitedLandsDataManager.instance().getSettlementNames();
        }
        return null;
    }

    @Override
    public void handleCommand(CommandSender sender, String[] args) {

        if (args.length == 0) {
            sendUsage(sender);
            return;
        }

        var settlement = getSettlement(sender, args[0]);
        if (settlement == null) {
            return;
        }

        sendModifierList(sender, settlement);
    }

}
