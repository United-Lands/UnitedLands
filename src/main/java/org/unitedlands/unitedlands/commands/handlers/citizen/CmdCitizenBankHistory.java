package org.unitedlands.unitedlands.commands.handlers.citizen;

import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.unitedlands.annotations.UnitedSubCommand;
import org.unitedlands.registrars.command.UnitedCommandExecutor;
import org.unitedlands.unitedlands.utils.BankHistoryUtils;

@UnitedSubCommand(
        parent = CmdCitizen.class,
        name = "bankhistory",
        description = "Shows the citizen's bank history",
        usage = "/citizen bankhistory [page]",
        playerOnly = true
)
public class CmdCitizenBankHistory implements UnitedCommandExecutor {

    @Override
    public void handleCommand(CommandSender sender, String[] args) {

        var player = (Player) sender;
        BankHistoryUtils.sendBankHistory(player, player.getUniqueId(), player.getName(), args);
    }

}
