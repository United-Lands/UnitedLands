package org.unitedlands.unitedlands.commands.handlers.settlementchunk.trust;

import java.util.List;
import java.util.stream.Collectors;

import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.unitedlands.annotations.UnitedSubCommand;
import org.unitedlands.unitedlands.classes.commandhandlers.SettlementChunkCommandHandler;
import org.unitedlands.unitedlands.managers.PlayerCacheManager;
import org.unitedlands.unitedlands.managers.UnitedLandsDataManager;
import org.unitedlands.unitedlands.utils.ColorUtils;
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

        var targetCitizen = UnitedLandsDataManager.instance().getCitizen(args[0]);
        if (targetCitizen == null) {
            United.messenger().send(context.player(), "general-errors.citizen-not-found", ColorUtils.escapeMiniMessage(args[0]));
            return;
        }
        var targetPlayer = targetCitizen.getPlayer();

        if (context.citizen().equals(targetCitizen)) {
            United.messenger().send(context.player(), "player.settlementchunk.trust.cannot-trust-yourself");
            return;
        }

        if (chunk.getTrustList().contains(targetCitizen)) {
            United.messenger().send(context.player(), "player.settlementchunk.trust.already-trusted", targetCitizen.getName());
            return;
        }

        chunk.addTrusted(targetCitizen);
        chunk.save();

        PlayerCacheManager.instance().refreshMembershipsForSettlementChunk(chunk);

        if (targetPlayer != null && targetPlayer.isOnline())
            United.messenger().send(targetPlayer, "player.settlementchunk.trust.trusted",
                    chunk.getCoordinates().toCleanString(), chunk.getSettlement().getCleanName());

        United.messenger().send(context.player(), "player.settlementchunk.trust.add-success", targetCitizen.getName());
    }

}
