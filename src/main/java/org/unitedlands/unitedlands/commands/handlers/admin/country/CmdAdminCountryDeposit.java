package org.unitedlands.unitedlands.commands.handlers.admin.country;

import java.util.List;

import org.bukkit.command.CommandSender;
import org.unitedlands.annotations.UnitedSubCommand;
import org.unitedlands.unitedlands.classes.BankRecordTransactionType;
import org.unitedlands.unitedlands.classes.commandhandlers.AdminCommandHandler;
import org.unitedlands.unitedlands.managers.UnitedLandsDataManager;
import org.unitedlands.unitedlands.managers.UnitedLandsEconomyManager;
import org.unitedlands.utils.United;

@UnitedSubCommand(
        parent = CmdAdminCountry.class,
        name = "deposit",
        description = "Deposits money into a country bank",
        usage = "/ula country deposit <country_name> <amount> [reason]",
        catchAll = true
)
public class CmdAdminCountryDeposit extends AdminCommandHandler {

    @Override
    public List<String> handleTab(CommandSender arg0, String[] args) {
        if (args.length == 1) {
            return UnitedLandsDataManager.instance().getCountryNames();
        }
        return null;
    }

    @Override
    public void handleCommand(CommandSender sender, String[] args) {

        if (args.length < 2) {
            sendUsage(sender);
            return;
        }

        var country = getCountry(sender, args[0]);
        if (country == null) {
            return;
        }

        var amount = parseAmount(sender, args[1]);
        if (amount == null)
            return;

        var reason = buildTransactionReason(sender, args, 2);
        if (reason == null)
            return;

        var economy = UnitedLandsEconomyManager.instance();
        if (!economy.deposit(country.getUuid(), amount, BankRecordTransactionType.ADMIN, reason)) {
            United.messenger().send(sender, "admin.transaction-failed", country.getCleanName());
            return;
        }

        United.messenger().send(sender, "admin.country.deposit.success", economy.format(amount), country.getCleanName());
    }

}
