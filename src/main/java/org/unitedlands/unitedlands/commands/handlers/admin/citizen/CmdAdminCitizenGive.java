package org.unitedlands.unitedlands.commands.handlers.admin.citizen;

import java.util.List;

import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.unitedlands.annotations.UnitedSubCommand;
import org.unitedlands.unitedlands.classes.BankRecordTransactionType;
import org.unitedlands.unitedlands.classes.commandhandlers.AdminCommandHandler;
import org.unitedlands.unitedlands.managers.UnitedLandsEconomyManager;
import org.unitedlands.utils.United;

@UnitedSubCommand(
        parent = CmdAdminCitizen.class,
        name = "give",
        description = "Gives money to a citizen and records it in their bank history",
        usage = "/ula citizen give <player> <amount> [reason]",
        catchAll = true
)
public class CmdAdminCitizenGive extends AdminCommandHandler {

    @Override
    public List<String> handleTab(CommandSender sender, String[] args) {
        if (args.length == 1)
            return Bukkit.getOnlinePlayers().stream().map(Player::getName).toList();
        return null;
    }

    @Override
    public void handleCommand(CommandSender sender, String[] args) {

        if (args.length < 2) {
            sendUsage(sender);
            return;
        }

        var citizen = getCitizen(sender, args[0]);
        if (citizen == null)
            return;

        var amount = parseAmount(sender, args[1]);
        if (amount == null)
            return;

        var reason = buildTransactionReason(sender, args, 2);
        if (reason == null)
            return;

        var economy = UnitedLandsEconomyManager.instance();
        if (!economy.deposit(citizen.getUuid(), amount, BankRecordTransactionType.ADMIN, reason)) {
            United.messenger().send(sender, "admin.transaction-failed", citizen.getName());
            return;
        }

        var formatted = economy.format(amount);
        var targetPlayer = citizen.getPlayer();
        if (targetPlayer != null && targetPlayer.isOnline())
            United.messenger().send(targetPlayer, "player.money.admin.given", formatted);

        United.messenger().send(sender, "admin.citizen.give.success", formatted, citizen.getName(),
                economy.format(economy.getBalance(citizen.getUuid())));
    }

}
