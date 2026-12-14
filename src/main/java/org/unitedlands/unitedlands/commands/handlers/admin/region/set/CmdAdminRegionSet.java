package org.unitedlands.unitedlands.commands.handlers.admin.region.set;

import org.bukkit.command.CommandSender;
import org.unitedlands.annotations.UnitedSubCommand;
import org.unitedlands.registrars.command.UnitedCommandExecutor;
import org.unitedlands.unitedlands.commands.handlers.admin.region.CmdAdminRegion;

@UnitedSubCommand(
    parent          = CmdAdminRegion.class,
    name            = "set",
    description     = "Admin region set commands",
    usage           = "/ula region set <command> <argument>"
)
public class CmdAdminRegionSet implements UnitedCommandExecutor {

    @Override
    public void handleCommand(CommandSender sender, String[] args) { }

}
