package org.unitedlands.unitedlands.commands.handlers.admin.country.claimwhitelist;

import org.bukkit.command.CommandSender;
import org.unitedlands.annotations.UnitedSubCommand;
import org.unitedlands.registrars.command.UnitedCommandExecutor;
import org.unitedlands.unitedlands.commands.handlers.admin.country.CmdAdminCountry;

@UnitedSubCommand(
        parent = CmdAdminCountry.class,
        name = "claimwhitelist",
        description = "Admin country claim whitelist commands",
        usage = "/ula country claimwhitelist <add|remove|list> <country> [settlement_name]"
)
public class CmdAdminCountryClaimWhitelist implements UnitedCommandExecutor {

    @Override
    public void handleCommand(CommandSender sender, String[] args) {
    }

}
