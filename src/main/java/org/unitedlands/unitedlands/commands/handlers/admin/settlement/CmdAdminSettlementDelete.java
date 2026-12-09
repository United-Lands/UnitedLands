package org.unitedlands.unitedlands.commands.handlers.admin.settlement;

import java.util.List;
import org.bukkit.command.CommandSender;
import org.unitedlands.annotations.UnitedSubCommand;
import org.unitedlands.unitedlands.classes.commandhandlers.AdminCommandHandler;

import org.unitedlands.unitedlands.managers.UnitedLandsDataManager;
import org.unitedlands.utils.United;
import org.unitedlands.unitedlands.classes.events.settlement.SettlementRemovalCause;

@UnitedSubCommand(
        parent = CmdAdminSettlement.class,
        name = "delete",
        description = "Deletes a settlement",
        usage = "/ula settlement delete <settlement_name>"
)
public class CmdAdminSettlementDelete extends AdminCommandHandler {

    @Override
    public void handleCommand(CommandSender sender, String[] args) {

        if (args.length != 1) {
            sendUsage(sender);
            return;
        }

        var settlement = getSettlement(sender, args[0]);
        if (settlement == null) {
            return;
        }

        if (settlement.isCapital()) {
            United.messenger().send(sender, "admin.settlement.delete.is-capital");
            return;
        }

        if (!UnitedLandsDataManager.instance().removeSettlement(settlement, SettlementRemovalCause.ADMIN, sender))
            return;
     
        United.messenger().broadcast("admin.settlement.delete.success", settlement.getCleanName());
    }

    @Override
    public List<String> handleTab(CommandSender sender, String[] args) {
        if (args.length == 1)
            return UnitedLandsDataManager.instance().getSettlementNames();
        return null;
    }

}
