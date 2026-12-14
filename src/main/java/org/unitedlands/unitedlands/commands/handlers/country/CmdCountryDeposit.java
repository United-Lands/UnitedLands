package org.unitedlands.unitedlands.commands.handlers.country;

import java.util.List;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.unitedlands.annotations.UnitedSubCommand;
import org.unitedlands.unitedlands.managers.PermissionManager;
import org.unitedlands.unitedlands.classes.BankRecordTransactionType;
import org.unitedlands.unitedlands.classes.commandhandlers.CountryCommandHandler;
import org.unitedlands.unitedlands.managers.UnitedLandsEconomyManager;
import org.unitedlands.utils.United;
import org.unitedlands.utils.UnitedEconomy;

@UnitedSubCommand(
        parent = CmdCountry.class,
        name = "deposit",
        description = "Deposits money in the country bank account",
        usage = "/country deposit <amount>",
        playerOnly = true
)
public class CmdCountryDeposit extends CountryCommandHandler {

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

        var citizen = getCitizen(player);
        if (citizen == null)
            return;

        var country = getCitizenCountry(citizen);
        if (country == null)
            return;

        if (!PermissionManager.instance().isInBankPlot(player, country)) {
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
            United.messenger().send(player, "general-errors.no-funds-player", UnitedLandsEconomyManager.instance().format(amount));
            return;
        }

        if (!UnitedLandsEconomyManager.instance().transfer(player.getUniqueId(), country.getUuid(), amount,
                BankRecordTransactionType.DEPOSIT, "Deposit to " + country.getName(), "Deposit by " + player.getName())) {
            United.messenger().send(player, "general-errors.transaction-failed");
            return;
        }

        United.messenger().send(player, "player.country.deposit.success", UnitedLandsEconomyManager.instance().format(amount));
    }

}
