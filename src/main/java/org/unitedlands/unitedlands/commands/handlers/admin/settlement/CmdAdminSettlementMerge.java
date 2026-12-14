package org.unitedlands.unitedlands.commands.handlers.admin.settlement;

import java.util.List;
import org.bukkit.command.CommandSender;
import org.unitedlands.annotations.UnitedSubCommand;
import org.unitedlands.registrars.command.UnitedCommandExecutor;

import org.unitedlands.unitedlands.managers.UnitedLandsDataManager;
import org.unitedlands.unitedlands.managers.UnitedLandsEconomyManager;
import org.unitedlands.utils.United;

@UnitedSubCommand(
        parent = CmdAdminSettlement.class,
        name = "merge",
        description = "Merges the target settlement into the prevailing settlement",
        usage = "/ula settlement merge <prevailing_settlement> <dissolving_settlement>",
        catchAll = true
)
public class CmdAdminSettlementMerge implements UnitedCommandExecutor {

    @Override
    public void handleCommand(CommandSender sender, String[] args) {

        if (args.length != 2) {
            sendUsage(sender);
            return;
        }

        var sourceSettlement = UnitedLandsDataManager.instance().getSettlement(args[0]);
        if (sourceSettlement == null) {
            United.messenger().send(sender, "general-errors.settlement-not-found", args[0]);
            return;
        }

        var targetSettlement = UnitedLandsDataManager.instance().getSettlement(args[1]);
        if (targetSettlement == null) {
            United.messenger().send(sender, "general-errors.settlement-not-found", args[1]);
            return;
        }

        if (targetSettlement.isCapital()) {
            United.messenger().send(sender, "admin.settlement.merge.is-capital", targetSettlement.getCleanName(),
                    targetSettlement.getCountry().getCleanName());
            return;
        }

        for (var settlement : List.of(sourceSettlement, targetSettlement)) {
            if (UnitedLandsEconomyManager.instance().hasNegativeBalance(settlement.getUuid())) {
                United.messenger().send(sender, "general-errors.merge-negative-balance", settlement.getCleanName());
                return;
            }
        }

        var targetName = targetSettlement.getCleanName();
        if (!UnitedLandsDataManager.instance().mergeSettlements(sourceSettlement, targetSettlement, sender))
            return;

        United.messenger().send(sender, "admin.settlement.merge.success", targetName, sourceSettlement.getCleanName());
    }

    @Override
    public List<String> handleTab(CommandSender sender, String[] args) {
        if (args.length <= 2) {
            return UnitedLandsDataManager.instance().getSettlementNames();
        }
        return null;
    }
}