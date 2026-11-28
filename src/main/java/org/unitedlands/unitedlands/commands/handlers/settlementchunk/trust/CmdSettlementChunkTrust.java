package org.unitedlands.unitedlands.commands.handlers.settlementchunk.trust;

import org.bukkit.command.CommandSender;
import org.unitedlands.annotations.UnitedSubCommand;
import org.unitedlands.registrars.command.UnitedCommandExecutor;
import org.unitedlands.unitedlands.commands.handlers.settlementchunk.CmdSettlementChunk;

@UnitedSubCommand(
    parent          = CmdSettlementChunk.class,
    name            = "trust",
    description     = "Manages plot trust",
    usage           = "/settlementchunk trust <add|remove|list> [player]",
    playerOnly      = true
)
public class CmdSettlementChunkTrust implements UnitedCommandExecutor {

    @Override
    public void handleCommand(CommandSender sender, String[] args) {
    }

}
