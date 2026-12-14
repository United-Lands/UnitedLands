package org.unitedlands.unitedlands.commands.handlers.admin.settlementchunk.trust;

import java.util.List;

import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.unitedlands.annotations.UnitedSubCommand;
import org.unitedlands.unitedlands.classes.commandhandlers.AdminCommandHandler;
import org.unitedlands.utils.United;

@UnitedSubCommand(
        parent = CmdAdminSettlementChunkTrust.class,
        name = "add",
        description = "Adds a player to the trust list of the settlement chunk you're standing in",
        usage = "/ula settlementchunk trust add <player>",
        playerOnly = true
)
public class CmdAdminSettlementChunkTrustAdd extends AdminCommandHandler {

    @Override
    public List<String> handleTab(CommandSender sender, String[] args) {
        if (args.length == 1)
            return Bukkit.getOnlinePlayers().stream().map(Player::getName).toList();
        return null;
    }

    @Override
    public void handleCommand(CommandSender sender, String[] args) {

        if (args.length != 1) {
            sendUsage(sender);
            return;
        }

        var player = (Player) sender;
        var chunk = getSettlementChunk(player);
        if (chunk == null)
            return;

        var citizen = getCitizen(player, args[0]);
        if (citizen == null)
            return;

        if (chunk.getTrustList().contains(citizen)) {
            United.messenger().send(player, "player.settlementchunk.trust.already-trusted", citizen.getName());
            return;
        }

        chunk.addTrusted(citizen);
        chunk.save();

        var coordinates = chunk.getCoordinates().toCleanString();
        var settlementName = chunk.getSettlement().getCleanName();

        var targetPlayer = citizen.getPlayer();
        if (targetPlayer != null && targetPlayer.isOnline())
            United.messenger().send(targetPlayer, "player.settlementchunk.trust.trusted", coordinates, settlementName);

        United.messenger().send(player, "admin.settlementchunk.trust.add-success", citizen.getName(), coordinates, settlementName);
    }

}
