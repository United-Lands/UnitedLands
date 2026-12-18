package org.unitedlands.unitedlands.commands.handlers.admin.settlementchunk;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;

import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.unitedlands.annotations.UnitedSubCommand;
import org.unitedlands.unitedlands.classes.Citizen;
import org.unitedlands.unitedlands.classes.SettlementChunk;
import org.unitedlands.unitedlands.classes.commandhandlers.AdminCommandHandler;
import org.unitedlands.utils.United;

@UnitedSubCommand(
        parent = CmdAdminSettlementChunk.class,
        name = "owner",
        description = "Sets or removes the owner of the settlement chunk you're standing in",
        usage = "/ula settlementchunk owner <player|none>",
        playerOnly = true
)
public class CmdAdminSettlementChunkOwner extends AdminCommandHandler {

    @Override
    public List<String> handleTab(CommandSender sender, String[] args) {
        if (args.length == 1) {
            var options = new ArrayList<String>();
            options.add("none");
            options.addAll(Bukkit.getOnlinePlayers().stream().map(Player::getName).toList());
            return options;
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

        var coordinates = chunk.getCoordinates().toCleanString();
        var settlementName = chunk.getSettlement().getCleanName();
        var previousOwner = chunk.getOwner();

        if (args[0].equalsIgnoreCase("none")) {
            if (previousOwner == null) {
                United.messenger().send(player, "player.settlementchunk.evict.not-owner");
                return;
            }

            chunk.releaseOwnership();
            chunk.save();

            notifyLost(previousOwner, chunk);
            United.messenger().send(player, "admin.settlementchunk.owner.removed", coordinates, settlementName);
            return;
        }

        var citizen = getCitizen(player, args[0]);
        if (citizen == null)
            return;

        if (citizen.equals(previousOwner)) {
            United.messenger().send(player, "admin.settlementchunk.owner.already-owner", citizen.getName());
            return;
        }

        if (previousOwner != null)
            chunk.releaseOwnership();
        chunk.setOwner(citizen);
        chunk.setSalePrice(null);
        chunk.setTrustList(new HashSet<>());
        chunk.save();

        if (previousOwner != null)
            notifyLost(previousOwner, chunk);

        var targetPlayer = citizen.getPlayer();
        if (targetPlayer != null && targetPlayer.isOnline())
            United.messenger().send(targetPlayer, "player.settlementchunk.owner.received", coordinates, settlementName);

        United.messenger().send(player, "admin.settlementchunk.owner.success", citizen.getName(), coordinates, settlementName);
    }

    private void notifyLost(Citizen previousOwner, SettlementChunk chunk) {
        var previousPlayer = previousOwner.getPlayer();
        if (previousPlayer != null && previousPlayer.isOnline())
            United.messenger().send(previousPlayer, "player.settlementchunk.owner.lost",
                    chunk.getCoordinates().toCleanString(), chunk.getSettlement().getCleanName());
    }

}
