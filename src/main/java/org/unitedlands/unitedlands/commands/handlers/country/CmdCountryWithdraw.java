package org.unitedlands.unitedlands.commands.handlers.country;

import java.util.List;
import org.bukkit.command.CommandSender;
import org.unitedlands.annotations.UnitedSubCommand;
import org.unitedlands.unitedlands.managers.PermissionManager;
import org.unitedlands.unitedlands.classes.BankRecordTransactionType;
import org.unitedlands.unitedlands.classes.commandhandlers.CountryCommandHandler;

import org.unitedlands.unitedlands.managers.UnitedLandsEconomyManager;
import org.unitedlands.utils.United;
import org.unitedlands.utils.UnitedEconomy;

@UnitedSubCommand(
    parent          = CmdCountry.class,
    name            = "withdraw",
    description     = "Withdraws money from the country bank account",
    usage           = "/country withdraw <amount>",
    playerOnly      = true
)
public class CmdCountryWithdraw extends CountryCommandHandler {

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

        var context = validate(sender, "country.withdraw");
        if (context == null)
            return;

        if (!PermissionManager.instance().isInBankPlot(context.player(), context.country())) {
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

        if (!UnitedLandsEconomyManager.instance().has(context.country().getUuid(), amount)) {
            United.messenger().send(context.player(), "general-errors.no-funds-country", UnitedLandsEconomyManager.instance().format(amount));
            return;
        }

        if (!UnitedLandsEconomyManager.instance().withdrawFromTreasury(context.country(), amount,
                BankRecordTransactionType.WITHDRAWAL, "Withdrawn by " + context.player().getName(), context.player()))
            return;
        UnitedLandsEconomyManager.instance().deposit(context.player().getUniqueId(), amount, BankRecordTransactionType.WITHDRAWAL, "Withdrawn from " + context.country().getName());

        United.messenger().send(context.player(), "player.country.withdraw.success", UnitedLandsEconomyManager.instance().format(amount));
    }

}
