package org.unitedlands.unitedlands.commands.handlers.admin.settlementchunk.trust;

import java.util.List;

import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.unitedlands.annotations.UnitedSubCommand;
import org.unitedlands.unitedlands.classes.Citizen;
import org.unitedlands.unitedlands.classes.commandhandlers.AdminCommandHandler;
import org.unitedlands.unitedlands.managers.UnitedLandsDataManager;
import org.unitedlands.unitedlands.utils.CoordinateUtils;
import org.unitedlands.utils.United;

@UnitedSubCommand(
        parent = CmdAdminSettlementChunkTrust.class,
        name = "remove",
        description = "Removes a player from the trust list of the settlement chunk you're standing in",
        usage = "/ula settlementchunk trust remove <player>",
        playerOnly = true
)
public class CmdAdminSettlementChunkTrustRemove extends AdminCommandHandler {

    @Override
    public List<String> handleTab(CommandSender sender, String[] args) {
        if (args.length == 1 && sender instanceof Player player) {
            var coordinates = CoordinateUtils.locationToChunkCoordinates(player.getLocation());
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

        var player = (Player) sender;
        var chunk = getSettlementChunk(player);
        if (chunk == null)
            return;

        var citizen = chunk.getTrustList().stream()
                .filter(c -> args[0].equalsIgnoreCase(c.getName()))
                .findFirst()
                .orElse(null);

        if (citizen == null) {
            United.messenger().send(player, "player.settlementchunk.trust.not-trusted", args[0]);
            return;
        }

        chunk.removeTrusted(citizen);
        chunk.save();

        var coordinates = chunk.getCoordinates().toCleanString();
        var settlementName = chunk.getSettlement().getCleanName();

        var targetPlayer = citizen.getPlayer();
        if (targetPlayer != null && targetPlayer.isOnline())
            United.messenger().send(targetPlayer, "player.settlementchunk.trust.untrusted", coordinates, settlementName);

        United.messenger().send(player, "admin.settlementchunk.trust.remove-success", citizen.getName(), coordinates, settlementName);
    }

}
