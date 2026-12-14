package org.unitedlands.unitedlands.commands.handlers.admin.region.trust;

import java.util.List;

import org.bukkit.command.CommandSender;
import org.unitedlands.annotations.UnitedSubCommand;
import org.unitedlands.unitedlands.classes.Citizen;
import org.unitedlands.unitedlands.classes.commandhandlers.AdminCommandHandler;
import org.unitedlands.unitedlands.managers.PlayerCacheManager;
import org.unitedlands.unitedlands.managers.UnitedLandsDataManager;
import org.unitedlands.utils.United;

@UnitedSubCommand(
        parent = CmdAdminRegionTrust.class,
        name = "remove",
        description = "Removes region trust from a player",
        usage = "/ula region trust remove <region> <player>"
)
public class CmdAdminRegionTrustRemove extends AdminCommandHandler {

    @Override
    public List<String> handleTab(CommandSender sender, String[] args) {
        if (args.length == 1) {
            return UnitedLandsDataManager.instance().getRegionNames();
        } else if (args.length == 2) {
            var region = UnitedLandsDataManager.instance().getRegion(args[0]);
            if (region != null)
                return region.getTrustList().stream().map(Citizen::getName).toList();
        }
        return null;
    }

    @Override
    public void handleCommand(CommandSender sender, String[] args) {

        if (args.length != 2) {
            sendUsage(sender);
            return;
        }

        var region = getRegion(sender, args[0]);
        if (region == null)
            return;

        var citizen = region.getTrustList().stream()
                .filter(c -> args[1].equalsIgnoreCase(c.getName()))
                .findFirst()
                .orElse(null);

        if (citizen == null) {
            United.messenger().send(sender, "admin.region.removetrust.not-trusted", args[1]);
            return;
        }

        region.removeTrusted(citizen);
        region.save();

        PlayerCacheManager.instance().refreshMembershipsForRegion(region);

        var targetPlayer = citizen.getPlayer();
        if (targetPlayer != null && targetPlayer.isOnline()) {
            United.messenger().send(targetPlayer, "player.region.removetrust.untrusted", region.getCleanName());
        }

        United.messenger().send(sender, "admin.region.removetrust.success", citizen.getName(), region.getCleanName());
    }

}
