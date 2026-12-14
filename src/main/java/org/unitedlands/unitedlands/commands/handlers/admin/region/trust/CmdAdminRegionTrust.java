package org.unitedlands.unitedlands.commands.handlers.admin.region.trust;

import org.bukkit.command.CommandSender;
import org.unitedlands.annotations.UnitedSubCommand;
import org.unitedlands.registrars.command.UnitedCommandExecutor;
import org.unitedlands.unitedlands.commands.handlers.admin.region.CmdAdminRegion;

@UnitedSubCommand(
    parent          = CmdAdminRegion.class,
    name            = "trust",
    description     = "Manages region trust",
    usage           = "/ula region trust <add|remove|list> <region> [player]"
)
public class CmdAdminRegionTrust implements UnitedCommandExecutor {

    @Override
    public void handleCommand(CommandSender sender, String[] args) {
    }

}
