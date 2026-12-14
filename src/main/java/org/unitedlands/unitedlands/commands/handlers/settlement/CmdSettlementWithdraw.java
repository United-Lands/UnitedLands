package org.unitedlands.unitedlands.commands.handlers.settlement;

import java.util.List;
import org.bukkit.command.CommandSender;
import org.unitedlands.annotations.UnitedSubCommand;
import org.unitedlands.unitedlands.managers.PermissionManager;
import org.unitedlands.unitedlands.classes.BankRecordTransactionType;
import org.unitedlands.unitedlands.classes.commandhandlers.SettlementCommandHandler;

import org.unitedlands.unitedlands.managers.UnitedLandsEconomyManager;
import org.unitedlands.utils.United;
import org.unitedlands.utils.UnitedEconomy;

@UnitedSubCommand(
        parent = CmdSettlement.class,
        name = "withdraw",
        description = "Withdraws money from a settlement's bank account",
        usage = "/settlement withdraw <amount>",
        playerOnly = true
)
public class CmdSettlementWithdraw extends SettlementCommandHandler {

    @Override
    public List<String> handleTab(CommandSender sender, String[] args) {
        return null;
    }

    @Override
    public void handleCommand(CommandSender sender, String[] args) {

        if (args.length != 1) {
            sendUsage(sender);
            return;
        }

        var context = validate(sender, "settlement.withdraw");
        if (context == null)
            return;

        if (!PermissionManager.instance().isInBankPlot(context.player(), context.settlement())) {
            United.messenger().send(context.player(), "general-errors.not-in-bank-plot");
            return;
        }

        var amount = United.economy().parseAmount(args[0]);
        if (amount == null) {
            United.messenger().send(context.player(), "general-errors.invalid-amount", args[0],
                    UnitedLandsEconomyManager.instance().format(UnitedEconomy.MAX_AMOUNT));
            return;
        }

        if (amount.signum() <= 0) {
            United.messenger().send(context.player(), "general-errors.amount-not-positive");
            return;
        }

        if (!UnitedLandsEconomyManager.instance().has(context.settlement().getUuid(), amount)) {
            United.messenger().send(context.player(), "general-errors.no-funds-settlement", UnitedLandsEconomyManager.instance().format(amount));
            return;
        }

        if (!UnitedLandsEconomyManager.instance().withdrawFromTreasury(context.settlement(), amount,
                BankRecordTransactionType.WITHDRAWAL, "Withdrawn by " + context.player().getName(), context.player()))
            return;
        UnitedLandsEconomyManager.instance().deposit(context.player().getUniqueId(), amount, BankRecordTransactionType.WITHDRAWAL, "Withdrawn from " + context.settlement().getCleanName());

        United.messenger().send(context.player(), "player.settlement.withdraw.success", UnitedLandsEconomyManager.instance().format(amount));
    }

}
