package org.unitedlands.unitedlands.commands.handlers.admin.citizen;

import org.bukkit.command.CommandSender;
import org.unitedlands.annotations.UnitedSubCommand;
import org.unitedlands.registrars.command.UnitedCommandExecutor;
import org.unitedlands.unitedlands.commands.handlers.admin.CmdAdmin;

@UnitedSubCommand(
        parent = CmdAdmin.class,
        name = "citizen",
        aliases = { "c" },
        description = "Admin citizen commands",
        usage = "/ula citizen <command>"
)
public class CmdAdminCitizen implements UnitedCommandExecutor {

    @Override
    public void handleCommand(CommandSender sender, String[] args) { }

}
