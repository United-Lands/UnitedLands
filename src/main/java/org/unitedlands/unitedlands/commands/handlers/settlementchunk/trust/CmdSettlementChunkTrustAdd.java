package org.unitedlands.unitedlands.commands.handlers.settlementchunk.trust;

import java.util.List;
import java.util.stream.Collectors;

import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.unitedlands.annotations.UnitedSubCommand;
import org.unitedlands.unitedlands.classes.commandhandlers.SettlementChunkCommandHandler;
import org.unitedlands.unitedlands.managers.PlayerCacheManager;
import org.unitedlands.utils.United;

@UnitedSubCommand(
        parent = CmdSettlementChunkTrust.class,
        name = "add",
        description = "Adds plot trust to a player",
        usage = "/settlementchunk trust add <player>",
        playerOnly = true
)
public class CmdSettlementChunkTrustAdd extends SettlementChunkCommandHandler {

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

        var context = validate(sender, null);
        if (context == null)
            return;

        var chunk = context.settlementChunk();
        if (!(isOwner(chunk, context.citizen()) || hasPermission("settlement.plot.trust", context.citizen(), chunk)))
            return;

        var targetPlayer = Bukkit.getPlayerExact(args[0]);
        if (targetPlayer == null) {
            United.messenger().send(context.player(), "general-errors.player-not-found", args[0]);
            return;
        }

        if (context.player().equals(targetPlayer)) {
            United.messenger().send(context.player(), "player.settlementchunk.trust.cannot-trust-yourself");
            return;
        }

        var targetCitizen = getCitizen(targetPlayer);
        if (targetCitizen == null)
            return;

        if (chunk.getTrustList().contains(targetCitizen)) {
            United.messenger().send(context.player(), "player.settlementchunk.trust.already-trusted", targetPlayer.getName());
            return;
        }

        chunk.addTrusted(targetCitizen);
        chunk.save();

        PlayerCacheManager.instance().refreshMembershipsForSettlementChunk(chunk);

        United.messenger().send(targetPlayer, "player.settlementchunk.trust.trusted",
                chunk.getCoordinates().toCleanString(), chunk.getSettlement().getCleanName());

        United.messenger().send(context.player(), "player.settlementchunk.trust.add-success", targetPlayer.getName());
    }

}
