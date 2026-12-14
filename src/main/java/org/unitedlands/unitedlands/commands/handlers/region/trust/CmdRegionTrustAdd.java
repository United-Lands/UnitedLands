package org.unitedlands.unitedlands.commands.handlers.region.trust;

import java.util.List;
import java.util.stream.Collectors;

import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.unitedlands.annotations.UnitedSubCommand;
import org.unitedlands.unitedlands.classes.commandhandlers.RegionCommandHandler;
import org.unitedlands.unitedlands.managers.PlayerCacheManager;
import org.unitedlands.unitedlands.managers.UnitedLandsDataManager;
import org.unitedlands.unitedlands.utils.ColorUtils;
import org.unitedlands.utils.United;

@UnitedSubCommand(
        parent = CmdRegionTrust.class,
        name = "add",
        description = "Adds region trust to a player",
        usage = "/region trust add <player>",
        playerOnly = true
)
public class CmdRegionTrustAdd extends RegionCommandHandler {

    @Override
    public List<String> handleTab(CommandSender sender, String[] args) {
        if (args.length == 1) {
            return Bukkit.getOnlinePlayers().stream().map(Player::getName).collect(Collectors.toList());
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

        var targetCitizen = UnitedLandsDataManager.instance().getCitizen(args[0]);
        if (targetCitizen == null) {
            United.messenger().send(context.player(), "general-errors.citizen-not-found", ColorUtils.escapeMiniMessage(args[0]));
            return;
        }

        if (context.citizen().equals(targetCitizen)) {
            United.messenger().send(context.player(), "player.region.addtrust.cannot-trust-yourself");
            return;
        }

        if (context.region().hasTrusted(targetCitizen)) {
            United.messenger().send(context.player(), "player.region.addtrust.already-trusted", targetCitizen.getName());
            return;
        }

        context.region().addTrusted(targetCitizen);
        context.region().save();

        PlayerCacheManager.instance().refreshMembershipsForRegion(context.region());

        var targetPlayer = targetCitizen.getPlayer();
        if (targetPlayer != null && targetPlayer.isOnline()) {
            United.messenger().send(targetPlayer, "player.region.addtrust.trusted", context.region().getCleanName());
        }

        United.messenger().send(context.player(), "player.region.addtrust.success", targetCitizen.getName());
    }

}
