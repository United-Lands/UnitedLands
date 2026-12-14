package org.unitedlands.unitedlands.commands.handlers.settlement;

import java.util.List;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.unitedlands.annotations.UnitedSubCommand;
import org.unitedlands.unitedlands.managers.PermissionManager;
import org.unitedlands.unitedlands.classes.BankRecordTransactionType;
import org.unitedlands.unitedlands.classes.commandhandlers.SettlementCommandHandler;
import org.unitedlands.unitedlands.managers.UnitedLandsEconomyManager;
import org.unitedlands.utils.United;
import org.unitedlands.utils.UnitedEconomy;

@UnitedSubCommand(parent = CmdSettlement.class, name = "deposit", description = "Deposits money in a settlement's bank account", usage = "/settlement deposit <amount>", playerOnly = true)
public class CmdSettlementDeposit extends SettlementCommandHandler {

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

        // Don't use the context for this command to avoid bankruptcy checks

        var player = (Player) sender;

        var citizen = getCitizen((Player) sender);
        if (citizen == null)
            return;

        var settlement = getCitizenSettlement(citizen);
        if (settlement == null)
            return;

        if (!PermissionManager.instance().isInBankPlot(player, settlement)) {
            United.messenger().send(player, "general-errors.not-in-bank-plot");
            return;
        }

        var amount = United.economy().parseAmount(args[0]);
        if (amount == null) {
            United.messenger().send(player, "general-errors.invalid-amount", args[0],
                    UnitedLandsEconomyManager.instance().format(UnitedEconomy.MAX_AMOUNT));
            return;
        }

        if (amount.signum() <= 0) {
            United.messenger().send(player, "general-errors.amount-not-positive");
            return;
        }

        if (!UnitedLandsEconomyManager.instance().has(player.getUniqueId(), amount)) {
            United.messenger().send(player, "general-errors.no-funds-player",
                    UnitedLandsEconomyManager.instance().format(amount));
            return;
        }

        if (!UnitedLandsEconomyManager.instance().transfer(player.getUniqueId(), settlement.getUuid(), amount,
                BankRecordTransactionType.DEPOSIT, "Deposit to " + settlement.getCleanName(), "Deposited by " + player.getName())) {
            United.messenger().send(player, "general-errors.transaction-failed");
            return;
        }

        United.messenger().send(player, "player.settlement.deposit.success",
                UnitedLandsEconomyManager.instance().format(amount));
    }

}
