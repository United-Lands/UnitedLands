package org.unitedlands.unitedlands.commands.handlers.region.trust;

import org.bukkit.command.CommandSender;
import org.unitedlands.annotations.UnitedSubCommand;
import org.unitedlands.unitedlands.classes.Citizen;
import org.unitedlands.unitedlands.classes.commandhandlers.RegionCommandHandler;
import org.unitedlands.utils.United;

@UnitedSubCommand(
        parent = CmdRegionTrust.class,
        name = "list",
        description = "Shows the region trust list",
        usage = "/region trust list",
        playerOnly = true
)
public class CmdRegionTrustList extends RegionCommandHandler {

    @Override
    public void handleCommand(CommandSender sender, String[] args) {

        var context = validate(sender, null);
        if (context == null)
            return;

        var trustListStr = String.join(", ", context.region().getTrustList().stream().map(Citizen::getName).toList());

        United.messenger().send(context.player(), "player.region.trustlist", context.region().getCleanName(),
                trustListStr.isEmpty() ? "-" : trustListStr);
    }

}
