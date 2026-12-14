package org.unitedlands.unitedlands.commands.handlers.admin.settlementchunk.trust;

import org.bukkit.command.CommandSender;
import org.unitedlands.annotations.UnitedSubCommand;
import org.unitedlands.registrars.command.UnitedCommandExecutor;
import org.unitedlands.unitedlands.commands.handlers.admin.settlementchunk.CmdAdminSettlementChunk;

@UnitedSubCommand(
    parent          = CmdAdminSettlementChunk.class,
    name            = "trust",
    description     = "Manages the trust list of the settlement chunk you're standing in",
    usage           = "/ula settlementchunk trust <add|remove|list> [player]",
    playerOnly      = true
)
public class CmdAdminSettlementChunkTrust implements UnitedCommandExecutor {

    @Override
    public void handleCommand(CommandSender sender, String[] args) { }

}
