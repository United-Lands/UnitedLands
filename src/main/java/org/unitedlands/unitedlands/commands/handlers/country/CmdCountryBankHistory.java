package org.unitedlands.unitedlands.commands.handlers.country;

import org.bukkit.command.CommandSender;
import org.unitedlands.annotations.UnitedSubCommand;
import org.unitedlands.unitedlands.classes.commandhandlers.CountryCommandHandler;
import org.unitedlands.unitedlands.utils.BankHistoryUtils;

@UnitedSubCommand(
        parent = CmdCountry.class,
        name = "bankhistory",
        description = "Shows the country's bank history",
        usage = "/country bankhistory [page]",
        playerOnly = true
)
public class CmdCountryBankHistory extends CountryCommandHandler {

    @Override
    public void handleCommand(CommandSender sender, String[] args) {

        var context = validate(sender, "country.bankhistory");
        if (context == null)
            return;

        BankHistoryUtils.sendBankHistory(context.player(), context.country().getUuid(),
                context.country().getName(), args);
    }

}
