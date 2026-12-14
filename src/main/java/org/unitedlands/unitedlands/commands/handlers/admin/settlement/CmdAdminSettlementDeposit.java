package org.unitedlands.unitedlands.commands.handlers.admin.settlement;

import java.util.List;
import org.bukkit.command.CommandSender;
import org.unitedlands.annotations.UnitedSubCommand;
import org.unitedlands.unitedlands.classes.BankRecordTransactionType;
import org.unitedlands.unitedlands.classes.commandhandlers.AdminCommandHandler;

import org.unitedlands.unitedlands.managers.UnitedLandsEconomyManager;
import org.unitedlands.unitedlands.managers.UnitedLandsDataManager;
import org.unitedlands.utils.United;

@UnitedSubCommand(
        parent = CmdAdminSettlement.class,
        name = "deposit",
        description = "Deposits money into the settlement bank",
        usage = "/ula settlement deposit <settlement_name> <amount> [reason]",
        catchAll = true
)
public class CmdAdminSettlementDeposit extends AdminCommandHandler {

    @Override
    public List<String> handleTab(CommandSender sender, String[] args) {
        if (args.length == 1)
            return UnitedLandsDataManager.instance().getSettlementNames();
        return null;
    }

    @Override
    public void handleCommand(CommandSender sender, String[] args) {

        if (args.length < 2) {
            sendUsage(sender);
            return;
        }

        var settlement = getSettlement(sender, args[0]);
        if (settlement == null) {
            return;
        }

        var amount = parseAmount(sender, args[1]);
        if (amount == null)
            return;

        var reason = buildTransactionReason(sender, args, 2);
        if (reason == null)
            return;

        var economy = UnitedLandsEconomyManager.instance();
        if (!economy.deposit(settlement.getUuid(), amount, BankRecordTransactionType.ADMIN, reason)) {
            United.messenger().send(sender, "admin.transaction-failed", settlement.getCleanName());
            return;
        }

        United.messenger().send(sender, "admin.settlement.deposit.success", economy.format(amount), settlement.getCleanName());
    }



}
