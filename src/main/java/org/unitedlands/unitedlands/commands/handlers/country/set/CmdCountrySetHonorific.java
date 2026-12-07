package org.unitedlands.unitedlands.commands.handlers.country.set;

import java.util.List;
import java.util.stream.Collectors;

import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.unitedlands.annotations.UnitedSubCommand;
import org.unitedlands.unitedlands.classes.Citizen;
import org.unitedlands.unitedlands.classes.commandhandlers.CountryCommandHandler;
import org.unitedlands.unitedlands.managers.UnitedLandsDataManager;
import org.unitedlands.unitedlands.utils.ColorUtils;
import org.unitedlands.unitedlands.utils.HonorificUtils;
import org.unitedlands.utils.United;

@UnitedSubCommand(
        parent = CmdCountrySet.class,
        name = "honorific",
        description = "Sets the country honorific of a citizen",
        usage = "/country set honorific <player> <honorific|none>",
        playerOnly = true,
        catchAll = true
)
public class CmdCountrySetHonorific extends CountryCommandHandler {

    @Override
    public void handleCommand(CommandSender sender, String[] args) {

        if (args.length < 2) {
            sendUsage(sender);
            return;
        }

        var context = validate(sender, "country.sethonorific");
        if (context == null)
            return;

        var targetCitizen = UnitedLandsDataManager.instance().getCitizen(args[0]);
        if (targetCitizen == null) {
            United.messenger().send(context.player(), "general-errors.citizen-not-found", ColorUtils.escapeMiniMessage(args[0]));
            return;
        }

        if (!context.country().equals(targetCitizen.getCountry())) {
            United.messenger().send(context.player(), "player.country.addrank.target-player-not-in-country", targetCitizen.getName(), context.country().getName());
            return;
        }

        var input = HonorificUtils.join(args, 1);
        var targetPlayer = targetCitizen.getPlayer();

        if (HonorificUtils.isClear(input)) {
            targetCitizen.setCountryHonorific(null);
            targetCitizen.save();
            if (targetPlayer != null && targetPlayer.isOnline() && !targetPlayer.equals(context.player()))
                United.messenger().send(targetPlayer, "player.country.sethonorific.removed");
            United.messenger().send(context.player(), "player.country.sethonorific.cleared", targetCitizen.getName());
            return;
        }

        var honorific = HonorificUtils.parse(sender, input, false);
        if (honorific == null)
            return;

        targetCitizen.setCountryHonorific(honorific);
        targetCitizen.save();

        if (targetPlayer != null && targetPlayer.isOnline() && !targetPlayer.equals(context.player()))
            United.messenger().send(targetPlayer, "player.country.sethonorific.received", honorific);
        United.messenger().send(context.player(), "player.country.sethonorific.success", targetCitizen.getName(), honorific);
    }

    @Override
    public List<String> handleTab(CommandSender sender, String[] args) {

        var citizen = UnitedLandsDataManager.instance().getCitizen((Player) sender);
        if (citizen == null || citizen.getCountry() == null)
            return null;

        if (args.length == 1)
            return citizen.getCountry().getCitizens().stream().map(Citizen::getName).collect(Collectors.toList());
        if (args.length == 2)
            return List.of("none");
        return null;
    }

}
