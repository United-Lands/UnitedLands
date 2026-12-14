package org.unitedlands.unitedlands.commands.handlers.admin.country;

import java.util.List;

import org.bukkit.command.CommandSender;
import org.unitedlands.annotations.UnitedSubCommand;
import org.unitedlands.unitedlands.classes.commandhandlers.AdminCommandHandler;
import org.unitedlands.unitedlands.managers.UnitedLandsDataManager;
import org.unitedlands.unitedlands.managers.UnitedLandsEconomyManager;
import org.unitedlands.utils.United;

@UnitedSubCommand(
        parent = CmdAdminCountry.class,
        name = "merge",
        description = "Merges the dissolving country into the prevailing country",
        usage = "/ula country merge <prevailing_country> <dissolving_country>"
)
public class CmdAdminCountryMerge extends AdminCommandHandler {

    @Override
    public void handleCommand(CommandSender sender, String[] args) {

        if (args.length != 2) {
            sendUsage(sender);
            return;
        }

        var prevailing = getCountry(sender, args[0]);
        if (prevailing == null)
            return;

        var merging = getCountry(sender, args[1]);
        if (merging == null)
            return;

        if (prevailing.equals(merging)) {
            United.messenger().send(sender, "player.country.merge.cannot-merge-self");
            return;
        }

        for (var country : List.of(prevailing, merging)) {
            if (UnitedLandsEconomyManager.instance().hasNegativeBalance(country.getUuid())) {
                United.messenger().send(sender, "general-errors.merge-negative-balance", country.getCleanName());
                return;
            }
        }

        var mergingName = merging.getCleanName();
        if (!UnitedLandsDataManager.instance().mergeCountries(prevailing, merging, sender))
            return;

        United.messenger().broadcast("player.country.merge.broadcast", prevailing.getCleanName(), mergingName);
        United.messenger().send(sender, "admin.country.merge.success", mergingName, prevailing.getCleanName());
    }

    @Override
    public List<String> handleTab(CommandSender sender, String[] args) {
        if (args.length <= 2)
            return UnitedLandsDataManager.instance().getCountryNames();
        return null;
    }

}
