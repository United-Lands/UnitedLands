package org.unitedlands.unitedlands.commands.handlers.settlementchunk.trust;

import org.bukkit.command.CommandSender;
import org.unitedlands.annotations.UnitedSubCommand;
import org.unitedlands.unitedlands.classes.Citizen;
import org.unitedlands.unitedlands.classes.commandhandlers.SettlementChunkCommandHandler;
import org.unitedlands.utils.United;

@UnitedSubCommand(
        parent = CmdSettlementChunkTrust.class,
        name = "list",
        description = "Shows the plot trust list",
        usage = "/settlementchunk trust list",
        playerOnly = true
)
public class CmdSettlementChunkTrustList extends SettlementChunkCommandHandler {

    @Override
    public void handleCommand(CommandSender sender, String[] args) {

        var context = validate(sender, null);
        if (context == null)
            return;

        var chunk = context.settlementChunk();
        var trustListStr = String.join(", ", chunk.getTrustList().stream().map(Citizen::getName).toList());

        United.messenger().send(context.player(), "player.settlementchunk.trust.list",
                chunk.getCoordinates().toCleanString(), trustListStr.isEmpty() ? "-" : trustListStr);
    }

}
