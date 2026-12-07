package org.unitedlands.unitedlands.commands.handlers.country.claimwhitelist;

import org.bukkit.command.CommandSender;
import org.unitedlands.annotations.UnitedSubCommand;
import org.unitedlands.registrars.command.UnitedCommandExecutor;
import org.unitedlands.unitedlands.commands.handlers.country.CmdCountry;

@UnitedSubCommand(
    parent          = CmdCountry.class,
    name            = "claimwhitelist",
    description     = "Manages which foreign settlements may claim in the country's regions",
    usage           = "/country claimwhitelist <add|remove|list> [settlement]",
    playerOnly      = true
)
public class CmdCountryClaimWhitelist implements UnitedCommandExecutor {

    @Override
    public void handleCommand(CommandSender sender, String[] args) {
    }

}
