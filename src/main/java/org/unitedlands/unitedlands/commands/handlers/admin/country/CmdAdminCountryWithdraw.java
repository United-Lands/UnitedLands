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
        name = "withdraw",
        description = "Withdraws money from a country bank",
        usage = "/ula country withdraw <country_name> <amount> [reason]",
        catchAll = true
)
public class CmdAdminCountryWithdraw extends AdminCommandHandler {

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
        if (!economy.has(country.getUuid(), amount)) {
            United.messenger().send(sender, "admin.insufficient-funds", country.getCleanName(),
                    economy.format(economy.getBalance(country.getUuid())));
            return;
        }

        if (!economy.withdrawFromTreasury(country, amount, BankRecordTransactionType.ADMIN, reason, sender))
            return;

        United.messenger().send(sender, "admin.country.withdraw.success", economy.format(amount), country.getCleanName());
    }

}
