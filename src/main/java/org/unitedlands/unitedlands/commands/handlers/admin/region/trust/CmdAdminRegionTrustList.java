package org.unitedlands.unitedlands.commands.handlers.admin.region.trust;

import java.util.List;

import org.bukkit.command.CommandSender;
import org.unitedlands.annotations.UnitedSubCommand;
import org.unitedlands.unitedlands.classes.Citizen;
import org.unitedlands.unitedlands.classes.commandhandlers.AdminCommandHandler;
import org.unitedlands.unitedlands.managers.UnitedLandsDataManager;
import org.unitedlands.utils.United;

@UnitedSubCommand(
        parent = CmdAdminRegionTrust.class,
        name = "list",
        description = "Shows the region trust list",
        usage = "/ula region trust list <region>"
)
public class CmdAdminRegionTrustList extends AdminCommandHandler {

    @Override
    public List<String> handleTab(CommandSender sender, String[] args) {
        if (args.length == 1) {
            return UnitedLandsDataManager.instance().getRegionNames();
        }
        return null;
    }

    @Override
    public void handleCommand(CommandSender sender, String[] args) {

        if (args.length != 1) {
            sendUsage(sender);
            return;
        }

        var region = getRegion(sender, args[0]);
        if (region == null)
            return;

        var trustListStr = String.join(", ", region.getTrustList().stream().map(Citizen::getName).toList());

        United.messenger().send(sender, "player.region.trustlist", region.getCleanName(),
                trustListStr.isEmpty() ? "-" : trustListStr);
    }

}
