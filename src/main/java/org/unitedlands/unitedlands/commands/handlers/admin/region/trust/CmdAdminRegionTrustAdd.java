package org.unitedlands.unitedlands.commands.handlers.admin.region.trust;

import java.util.List;
import java.util.stream.Collectors;

import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.unitedlands.annotations.UnitedSubCommand;
import org.unitedlands.unitedlands.classes.commandhandlers.AdminCommandHandler;
import org.unitedlands.unitedlands.managers.PlayerCacheManager;
import org.unitedlands.unitedlands.managers.UnitedLandsDataManager;
import org.unitedlands.utils.United;

@UnitedSubCommand(
        parent = CmdAdminRegionTrust.class,
        name = "add",
        description = "Adds region trust to a player",
        usage = "/ula region trust add <region> <player>"
)
public class CmdAdminRegionTrustAdd extends AdminCommandHandler {

    @Override
    public List<String> handleTab(CommandSender sender, String[] args) {
        if (args.length == 1) {
            return UnitedLandsDataManager.instance().getRegionNames();
        } else if (args.length == 2) {
            return Bukkit.getOnlinePlayers().stream().map(Player::getName).collect(Collectors.toList());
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

        var citizen = getCitizen(sender, args[1]);
        if (citizen == null)
            return;

        if (region.hasTrusted(citizen)) {
            United.messenger().send(sender, "admin.region.addtrust.already-trusted", citizen.getName(), region.getCleanName());
            return;
        }

        region.addTrusted(citizen);
        region.save();

        PlayerCacheManager.instance().refreshMembershipsForRegion(region);

        var targetPlayer = citizen.getPlayer();
        if (targetPlayer != null && targetPlayer.isOnline()) {
            United.messenger().send(targetPlayer, "player.region.addtrust.trusted", region.getCleanName());
        }

        United.messenger().send(sender, "admin.region.addtrust.success", citizen.getName(), region.getCleanName());
    }

}
