package org.unitedlands.unitedlands.commands.handlers.admin.settlementchunk.trust;

import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.unitedlands.annotations.UnitedSubCommand;
import org.unitedlands.unitedlands.classes.Citizen;
import org.unitedlands.unitedlands.classes.commandhandlers.AdminCommandHandler;
import org.unitedlands.utils.United;

@UnitedSubCommand(
        parent = CmdAdminSettlementChunkTrust.class,
        name = "list",
        description = "Shows the trust list of the settlement chunk you're standing in",
        usage = "/ula settlementchunk trust list",
        playerOnly = true
)
public class CmdAdminSettlementChunkTrustList extends AdminCommandHandler {

    @Override
    public void handleCommand(CommandSender sender, String[] args) {

        var player = (Player) sender;
        var chunk = getSettlementChunk(player);
        if (chunk == null)
            return;

        var trustList = String.join(", ", chunk.getTrustList().stream().map(Citizen::getName).toList());

        United.messenger().send(player, "player.settlementchunk.trust.list",
                chunk.getCoordinates().toCleanString(), trustList.isEmpty() ? "-" : trustList);
    }

}
