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
        name = "withdraw",
        description = "Withdraws money from the settlement bank",
        usage = "/ula settlement withdraw <settlement_name> <amount> [reason]",
        catchAll = true
)
public class CmdAdminSettlementWithdraw extends AdminCommandHandler {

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
        if (!economy.has(settlement.getUuid(), amount)) {
            United.messenger().send(sender, "admin.insufficient-funds", settlement.getCleanName(),
                    economy.format(economy.getBalance(settlement.getUuid())));
            return;
        }

        if (!economy.withdrawFromTreasury(settlement, amount, BankRecordTransactionType.ADMIN, reason, sender))
            return;

        United.messenger().send(sender, "admin.settlement.withdraw.success", economy.format(amount), settlement.getCleanName());
    }



}
