package org.unitedlands.unitedlands.commands.handlers.region.trust;

import org.bukkit.command.CommandSender;
import org.unitedlands.annotations.UnitedSubCommand;
import org.unitedlands.registrars.command.UnitedCommandExecutor;
import org.unitedlands.unitedlands.commands.handlers.region.CmdRegion;

@UnitedSubCommand(
    parent          = CmdRegion.class,
    name            = "trust",
    description     = "Manages region trust",
    usage           = "/region trust <add|remove|list> [player]",
    playerOnly      = true
)
public class CmdRegionTrust implements UnitedCommandExecutor {

    @Override
    public void handleCommand(CommandSender sender, String[] args) {
    }

}
