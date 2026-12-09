package org.unitedlands.unitedlands.commands.handlers.country;

import java.util.List;

import org.bukkit.command.CommandSender;
import org.unitedlands.annotations.UnitedSubCommand;
import org.unitedlands.unitedlands.classes.Confirmation;
import org.unitedlands.unitedlands.classes.commandhandlers.CountryCommandHandler;
import org.unitedlands.unitedlands.managers.UnitedLandsDataManager;
import org.unitedlands.utils.United;

@UnitedSubCommand(
        parent = CmdCountry.class,
        name = "merge",
        description = "Merges the target country into this country",
        usage = "/country merge <target_country>",
        playerOnly = true
)
public class CmdCountryMerge extends CountryCommandHandler {

    @Override
    public List<String> handleTab(CommandSender sender, String[] args) {
        if (args.length == 1)
            return UnitedLandsDataManager.instance().getCountryNames();
        return null;
    }

    @Override
    public void handleCommand(CommandSender sender, String[] args) {

        if (args.length != 1) {
            sendUsage(sender);
            return;
        }

        var context = validate(sender, "country.merge");
        if (context == null)
            return;

        var targetCountry = UnitedLandsDataManager.instance().getCountry(args[0]);
        if (targetCountry == null) {
            United.messenger().send(sender, "general-errors.country-not-found", args[0]);
            return;
        }

        if (!checkMerge(context.player(), context.country(), targetCountry))
            return;

        var targetLeaderPlayer = getOnlineLeader(context.player(), targetCountry);
        if (targetLeaderPlayer == null)
            return;

        Confirmation confirmation = new Confirmation("merge-country");
        confirmation.setValidator(() -> {
            if (revalidate(context, "country.merge")
                    && checkMerge(context.player(), context.country(), targetCountry)
                    && targetCountry.getLeader().getUuid().equals(targetLeaderPlayer.getUniqueId()))
                return true;
            United.messenger().send(targetLeaderPlayer, "confirmation.conditions-changed");
            return false;
        });
        confirmation.setRunnable(() -> {
            var targetCountryName = targetCountry.getCleanName();
            if (!UnitedLandsDataManager.instance().mergeCountries(context.country(), targetCountry, context.player()))
                return;

            United.messenger().broadcast("player.country.merge.broadcast", context.country().getCleanName(), targetCountryName);
        })
                .setTitle(United.messenger().get("player.country.merge.confirm",
                        context.country().getCleanName(), targetCountry.getCleanName()))
                .setSender(context.player())
                .setReceiver(targetLeaderPlayer)
                .send();
    }

}
