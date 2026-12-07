package org.unitedlands.unitedlands.commands.handlers.country.claimwhitelist;

import org.bukkit.command.CommandSender;
import org.unitedlands.annotations.UnitedSubCommand;
import org.unitedlands.unitedlands.classes.Settlement;
import org.unitedlands.unitedlands.classes.commandhandlers.CountryCommandHandler;
import org.unitedlands.utils.United;

@UnitedSubCommand(
        parent = CmdCountryClaimWhitelist.class,
        name = "list",
        description = "Shows the country's claim whitelist",
        usage = "/country claimwhitelist list",
        playerOnly = true
)
public class CmdCountryClaimWhitelistList extends CountryCommandHandler {

    @Override
    public void handleCommand(CommandSender sender, String[] args) {

        var context = validate(sender, null);
        if (context == null)
            return;

        var country = context.country();
        var whitelist = country.getSettlementClaimWhitelist();

        if (whitelist.isEmpty()) {
            United.messenger().send(context.player(), "player.country.claimwhitelist.list.empty", country.getCleanName());
            return;
        }

        var whitelistStr = String.join(", ", whitelist.stream().map(Settlement::getName).sorted(String.CASE_INSENSITIVE_ORDER).toList());

        United.messenger().send(context.player(), "player.country.claimwhitelist.list.success", country.getCleanName(), whitelistStr);
    }

}
