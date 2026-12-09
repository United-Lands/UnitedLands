package org.unitedlands.unitedlands.commands.handlers.country.rank;

import java.util.List;
import java.util.stream.Collectors;

import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.unitedlands.annotations.UnitedSubCommand;
import org.unitedlands.unitedlands.classes.Citizen;
import org.unitedlands.unitedlands.classes.Confirmation;
import org.unitedlands.unitedlands.classes.commandhandlers.CountryCommandHandler;

import org.unitedlands.unitedlands.managers.PermissionManager;
import org.unitedlands.unitedlands.managers.UnitedLandsDataManager;
import org.unitedlands.unitedlands.utils.ColorUtils;
import org.unitedlands.utils.United;
import org.unitedlands.unitedlands.classes.events.country.CountryPreRankChangeEvent;
import org.unitedlands.unitedlands.classes.events.RankChangeType;
import org.unitedlands.unitedlands.utils.PreActionUtils;

@UnitedSubCommand(
        parent = CmdCountryRank.class,
        name = "add",
        description = "Adds a country rank to a citizen",
        usage = "/country rank add <player> <rank>",
        playerOnly = true,
        catchAll = true
)
public class CmdCountryRankAdd extends CountryCommandHandler {

    @Override
    public List<String> handleTab(CommandSender sender, String[] args) {

        var citizen = getCitizen((Player) sender);
        if (citizen == null)
            return null;
        var country = getCitizenCountry(citizen);
        if (country == null)
            return null;

        switch (args.length) {
            case 1:
                return country.getCitizens().stream().map(Citizen::getName).collect(Collectors.toList());
            case 2:
                return PermissionManager.instance().getCountryRanks();
            default:
                break;
        }
        return null;
    }

    @Override
    public void handleCommand(CommandSender sender, String[] args) {

        if (args.length != 2) {
            sendUsage(sender);
            return;
        }

        var context = validate(sender, null);
        if (context == null)
            return;

        var targetCitizen = UnitedLandsDataManager.instance().getCitizen(args[0]);
        if (targetCitizen == null) {
            United.messenger().send(context.player(), "general-errors.citizen-not-found", ColorUtils.escapeMiniMessage(args[0]));
            return;
        }
        var targetPlayer = targetCitizen.getPlayer();

        if (!context.country().equals(targetCitizen.getCountry())) {
            United.messenger().send(context.player(), "player.country.addrank.target-player-not-in-country", targetCitizen.getName(), context.country().getName());
            return;
        }

        if (!PermissionManager.instance().getCountryRanks().contains(args[1])) {
            United.messenger().send(context.player(), "admin.country.unknown-rank", args[1]);
            return;
        }

        if (targetCitizen.getCountryRanks().contains(args[1])) {
            United.messenger().send(context.player(), "player.country.addrank.rank-already-owned", targetCitizen.getName(), args[1]);
            return;
        }

        if (args[1].equals("leader")) {

            if (!hasPermission("country.manage.ranks.leader", context.citizen()))
                return;

            var confirmation = new Confirmation("new-leader");
            confirmation.setValidator(() -> {
                if (!revalidate(context, "country.manage.ranks.leader"))
                    return false;
                if (!context.country().equals(targetCitizen.getCountry())) {
                    United.messenger().send(context.player(), "player.country.addrank.target-player-not-in-country", targetCitizen.getName(), context.country().getName());
                    return false;
                }
                if (targetCitizen.hasCountryRank("leader")) {
                    United.messenger().send(context.player(), "player.country.addrank.rank-already-owned", targetCitizen.getName(), "leader");
                    return false;
                }
                return true;
            });
            confirmation.setRunnable(() -> {

                if (!PreActionUtils.call(new CountryPreRankChangeEvent(context.country(), targetCitizen, "leader", RankChangeType.ADD, context.player())))
                    return;

                var currentLeader = context.country().getLeader();
                if (currentLeader != null) {
                    currentLeader.removeCountryRank("leader");
                    currentLeader.save();
                }

                targetCitizen.addCountryRank("leader");
                targetCitizen.save();

                var currentLeaderPlayer = currentLeader != null ? currentLeader.getPlayer() : null;
                if (currentLeaderPlayer != null && currentLeaderPlayer.isOnline()) {
                    United.messenger().send(currentLeaderPlayer, "player.country.removerank.rank-lost", "leader");
                }
                if (targetPlayer != null && targetPlayer.isOnline()) {
                    United.messenger().send(targetPlayer, "player.country.addrank.rank-received", "leader");
                }

                United.messenger().send(context.player(), "player.country.addrank.success", "leader", targetCitizen.getName());
            })
                    .setTitle(United.messenger().get("player.country.addrank.confirm-new-leader", targetCitizen.getName()))
                    .setSender(context.player())
                    .setReceiver(context.player())
                    .send();

            return;

        } else {

            if (!hasPermission("country.manage.ranks.other", context.citizen()))
                return;

            if (!PreActionUtils.call(new CountryPreRankChangeEvent(context.country(), targetCitizen, args[1], RankChangeType.ADD, context.player())))
                return;
            targetCitizen.addCountryRank(args[1]);
            targetCitizen.save();

            if (targetPlayer != null && targetPlayer.isOnline()) {
                United.messenger().send(targetPlayer, "player.country.addrank.rank-received", args[1]);
            }

        }

        United.messenger().send(context.player(), "player.country.addrank.success", args[1], targetCitizen.getName());

    }

}
