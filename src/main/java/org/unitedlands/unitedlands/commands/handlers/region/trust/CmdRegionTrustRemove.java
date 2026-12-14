package org.unitedlands.unitedlands.commands.handlers.region.trust;

import java.util.List;

import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.unitedlands.annotations.UnitedSubCommand;
import org.unitedlands.unitedlands.classes.Citizen;
import org.unitedlands.unitedlands.classes.commandhandlers.RegionCommandHandler;
import org.unitedlands.unitedlands.managers.PlayerCacheManager;
import org.unitedlands.utils.United;

@UnitedSubCommand(
        parent = CmdRegionTrust.class,
        name = "remove",
        description = "Removes region trust from a player",
        usage = "/region trust remove <player>",
        playerOnly = true
)
public class CmdRegionTrustRemove extends RegionCommandHandler {

    @Override
    public List<String> handleTab(CommandSender sender, String[] args) {
        if (args.length == 1) {
            var region = PlayerCacheManager.instance().getPlayerCache((Player) sender).getCachedRegion();
            if (region != null)
                return region.getTrustList().stream().map(Citizen::getName).toList();
        }
        return null;
    }

    @Override
    public void handleCommand(CommandSender sender, String[] args) {

        if (args.length != 1) {
            sendUsage(sender);
            return;
        }

        var context = validate(sender, "region.manage.trust");
        if (context == null)
            return;

        var targetCitizen = context.region().getTrustList().stream()
                .filter(c -> args[0].equalsIgnoreCase(c.getName()))
                .findFirst()
                .orElse(null);

        if (targetCitizen == null) {
            United.messenger().send(context.player(), "player.region.removetrust.not-trusted", args[0]);
            return;
        }

        context.region().removeTrusted(targetCitizen);
        context.region().save();

        PlayerCacheManager.instance().refreshMembershipsForRegion(context.region());

        var targetPlayer = targetCitizen.getPlayer();
        if (targetPlayer != null && targetPlayer.isOnline()) {
            United.messenger().send(targetPlayer, "player.region.removetrust.untrusted", context.region().getCleanName());
        }

        United.messenger().send(context.player(), "player.region.removetrust.success", targetCitizen.getName());
    }

}
