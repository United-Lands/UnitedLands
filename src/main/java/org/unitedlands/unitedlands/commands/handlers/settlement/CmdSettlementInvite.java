package org.unitedlands.unitedlands.commands.handlers.settlement;

import java.util.List;
import java.util.stream.Collectors;

import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.unitedlands.annotations.UnitedSubCommand;
import org.unitedlands.unitedlands.classes.Citizen;
import org.unitedlands.unitedlands.classes.Confirmation;
import org.unitedlands.unitedlands.classes.commandhandlers.SettlementCommandHandler;

import org.unitedlands.utils.United;
import org.unitedlands.unitedlands.classes.events.settlement.SettlementCitizenAddCause;
import org.unitedlands.unitedlands.managers.UnitedLandsDataManager;

@UnitedSubCommand(
        parent = CmdSettlement.class,
        name = "invite",
        description = "Invites a player to the settlement",
        usage = "/settlement invite <player>",
        playerOnly = true
)
public class CmdSettlementInvite extends SettlementCommandHandler {

    @Override
    public List<String> handleTab(CommandSender sender, String[] args) {
        if (args.length == 1) {
            return Bukkit.getOnlinePlayers().stream().map(Player::getName).collect(Collectors.toList());
        }
        return null;
    }

    @Override
    public void handleCommand(CommandSender sender, String[] args) {

        if (args.length != 1) {
            sendUsage(sender);
            return;
        }

        var context = validate(sender, "settlement.invite");
        if (context == null)
            return;

        var targetPlayer = Bukkit.getPlayerExact(args[0]);
        if (targetPlayer == null || !targetPlayer.isOnline()) {
            United.messenger().send(context.player(), "general-errors.player-not-found", args[0]);
            return;
        }

        var targetCitizen = getCitizen(targetPlayer);
        if (targetCitizen == null)
            return;

        if (!checkInvite(context, targetCitizen))
            return;

        Confirmation invite = new Confirmation("settlement-invite");
        invite.setValidator(() -> {
            if (revalidate(context, "settlement.invite") && checkInvite(context, targetCitizen))
                return true;
            United.messenger().send(targetPlayer, "confirmation.conditions-changed");
            return false;
        });
        invite.setRunnable(() -> {

            if (!UnitedLandsDataManager.instance().addCitizenToSettlement(context.settlement(), targetCitizen,
                    SettlementCitizenAddCause.INVITE, targetPlayer))
                return;

            United.messenger().send(context.settlement().getOnlinePlayers(), "player.settlement.invite.player-joined", targetPlayer.getName());
            United.messenger().send(targetPlayer, "player.settlement.invite.player-message", context.settlement().getCleanName());
        })
                .setTitle(United.messenger().get("player.settlement.invite.invite-message", context.settlement().getCleanName()))
                .setSender(context.player())
                .setReceiver(targetPlayer)
                .send();
    }

    private boolean checkInvite(SettlementCommandHandlerContext context, Citizen targetCitizen) {
        if (targetCitizen.hasSettlement()) {
            United.messenger().send(context.player(), "player.settlement.invite.already-in-settlement");
            return false;
        }
        return true;
    }

}
