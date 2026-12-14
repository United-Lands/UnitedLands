package org.unitedlands.unitedlands.commands.handlers.money;

import java.math.BigDecimal;
import java.util.List;

import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.unitedlands.annotations.UnitedCommand;
import org.unitedlands.registrars.command.UnitedCommandExecutor;
import org.unitedlands.unitedlands.classes.BankRecordTransactionType;
import org.unitedlands.unitedlands.managers.UnitedLandsDataManager;
import org.unitedlands.unitedlands.managers.UnitedLandsEconomyManager;
import org.unitedlands.unitedlands.utils.ColorUtils;
import org.unitedlands.utils.United;

@UnitedCommand (
    name = "paymoney",
    aliases = { "pay" },
    usage = "/pay <player> <amount>",
    description = "Pays money to a player",
    playerOnly = true
)
public class CmdPay implements UnitedCommandExecutor {

    
    @Override
    public List<String> handleTab(CommandSender sender, String[] args) {
        if (args.length == 1)
            return Bukkit.getOnlinePlayers().stream().map(Player::getName).toList();
        return null;
    }

    @Override
    public void handleCommand(CommandSender sender, String[] args) {

        if (args.length != 2) {
            sendUsage(sender);
            return;
        }

        var player = (Player) sender;

        var targetCitizen = UnitedLandsDataManager.instance().getCitizen(args[0]);
        if (targetCitizen == null) {
            United.messenger().send(player, "general-errors.player-not-found", ColorUtils.escapeMiniMessage(args[0]));
            return;
        }

        BigDecimal amount = new BigDecimal(0);
        try {
            amount = new BigDecimal(args[1]);
        } catch (Exception ex) {
            United.messenger().send(player, "general-errors.wrong-number-format", args[1]);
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

        if (!UnitedLandsEconomyManager.instance().transfer(player.getUniqueId(), targetCitizen.getUuid(), amount,
                BankRecordTransactionType.TRANSFER, "Payment to " + targetCitizen.getName(), "Payment from " + player.getName())) {
            United.messenger().send(player, "general-errors.transaction-failed");
            return;
        }

        United.messenger().send(player, "player.money.pay.success", UnitedLandsEconomyManager.instance().format(amount), targetCitizen.getName());
        var targetPlayer = targetCitizen.getPlayer();
        if (targetPlayer != null && targetPlayer.isOnline()) {
            United.messenger().send(targetPlayer, "player.money.pay.received", UnitedLandsEconomyManager.instance().format(amount), player.getName());
        }

    }

}
