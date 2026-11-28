package org.unitedlands.unitedlands.commands.handlers.settlementchunk.trust;

import java.util.List;

import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.unitedlands.annotations.UnitedSubCommand;
import org.unitedlands.unitedlands.classes.Citizen;
import org.unitedlands.unitedlands.classes.commandhandlers.SettlementChunkCommandHandler;
import org.unitedlands.unitedlands.managers.PlayerCacheManager;
import org.unitedlands.unitedlands.managers.UnitedLandsDataManager;
import org.unitedlands.unitedlands.utils.CoordinateUtils;
import org.unitedlands.utils.United;

@UnitedSubCommand(
        parent = CmdSettlementChunkTrust.class,
        name = "remove",
        description = "Removes plot trust from a player",
        usage = "/settlementchunk trust remove <player>",
        playerOnly = true
)
public class CmdSettlementChunkTrustRemove extends SettlementChunkCommandHandler {

    @Override
    public List<String> handleTab(CommandSender sender, String[] args) {
        if (args.length == 1) {
            var coordinates = CoordinateUtils.locationToChunkCoordinates(((Player) sender).getLocation());
            var chunk = UnitedLandsDataManager.instance().getSettlementChunk(coordinates);
            if (chunk != null)
                return chunk.getTrustList().stream().map(Citizen::getName).toList();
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

        var targetCitizen = chunk.getTrustList().stream()
                .filter(c -> args[0].equalsIgnoreCase(c.getName()))
                .findFirst()
                .orElse(null);

        if (targetCitizen == null) {
            United.messenger().send(context.player(), "player.settlementchunk.trust.not-trusted", args[0]);
            return;
        }

        chunk.removeTrusted(targetCitizen);
        chunk.save();

        PlayerCacheManager.instance().refreshMembershipsForSettlementChunk(chunk);

        var targetPlayer = targetCitizen.getPlayer();
        if (targetPlayer != null && targetPlayer.isOnline()) {
            United.messenger().send(targetPlayer, "player.settlementchunk.trust.untrusted",
                    chunk.getCoordinates().toCleanString(), chunk.getSettlement().getCleanName());
        }

        United.messenger().send(context.player(), "player.settlementchunk.trust.remove-success", targetCitizen.getName());
    }

}
