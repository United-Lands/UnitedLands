package org.unitedlands.unitedlands.commands.handlers.admin.country.title;

import org.bukkit.command.CommandSender;
import org.unitedlands.annotations.UnitedSubCommand;
import org.unitedlands.registrars.command.UnitedCommandExecutor;
import org.unitedlands.unitedlands.commands.handlers.admin.country.CmdAdminCountry;

@UnitedSubCommand(
        parent = CmdAdminCountry.class,
        name = "title",
        description = "Admin country title commands",
        usage = "/ula country title <grant|revoke|unequip> <country> [title]"
)
public class CmdAdminCountryTitle implements UnitedCommandExecutor {

    @Override
    public void handleCommand(CommandSender sender, String[] args) {
    }

}
