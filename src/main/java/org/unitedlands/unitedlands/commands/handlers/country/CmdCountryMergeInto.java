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
        name = "mergeinto",
        description = "Merges this country into the target country",
        usage = "/country mergeinto <target_country>",
        playerOnly = true
)
public class CmdCountryMergeInto extends CountryCommandHandler {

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

        if (!checkMerge(context.player(), targetCountry, context.country()))
            return;

        if (getOnlineLeader(context.player(), targetCountry) == null)
            return;

        var mergeConfirm = new Confirmation("merge-country-into");
        mergeConfirm.setValidator(() -> revalidate(context, "country.merge")
                && checkMerge(context.player(), targetCountry, context.country()));
        mergeConfirm.setRunnable(() -> {

            var targetLeaderPlayer = getOnlineLeader(context.player(), targetCountry);
            if (targetLeaderPlayer == null)
                return;

            var targetMergeConfirm = new Confirmation("merge-country-request");
            targetMergeConfirm.setValidator(() -> {
                if (revalidate(context, "country.merge")
                        && checkMerge(context.player(), targetCountry, context.country())
                        && targetCountry.getLeader().getUuid().equals(targetLeaderPlayer.getUniqueId()))
                    return true;
                United.messenger().send(targetLeaderPlayer, "confirmation.conditions-changed");
                return false;
            });
            targetMergeConfirm.setRunnable(() -> {
                var mergingCountryName = context.country().getCleanName();
                if (!UnitedLandsDataManager.instance().mergeCountries(targetCountry, context.country(), context.player()))
                    return;

                United.messenger().broadcast("player.country.merge.broadcast", targetCountry.getCleanName(), mergingCountryName);
            })
                    .setTitle(United.messenger().get("player.country.merge.request", context.country().getCleanName()))
                    .setSender(context.player())
                    .setReceiver(targetLeaderPlayer)
                    .send();

        })
                .setTitle(United.messenger().get("player.country.merge.confirm-into", targetCountry.getCleanName()))
                .setSender(context.player())
                .setReceiver(context.player())
                .send();
    }

}
