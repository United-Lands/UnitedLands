package org.unitedlands.unitedlands.commands.handlers.settlement;

import org.bukkit.command.CommandSender;
import org.unitedlands.annotations.UnitedSubCommand;
import org.unitedlands.unitedlands.classes.commandhandlers.SettlementCommandHandler;
import org.unitedlands.unitedlands.utils.BankHistoryUtils;

@UnitedSubCommand(
        parent = CmdSettlement.class,
        name = "bankhistory",
        description = "Shows the settlement's bank history",
        usage = "/settlement bankhistory [page]",
        playerOnly = true
)
public class CmdSettlementBankHistory extends SettlementCommandHandler {

    @Override
    public void handleCommand(CommandSender sender, String[] args) {

        var context = validate(sender, "settlement.bankhistory");
        if (context == null)
            return;

        BankHistoryUtils.sendBankHistory(context.player(), context.settlement().getUuid(),
                context.settlement().getCleanName(), args);
    }

}
