package org.unitedlands.unitedlands.commands.handlers.admin.country.title;

import java.util.List;

import org.bukkit.command.CommandSender;
import org.unitedlands.annotations.UnitedSubCommand;
import org.unitedlands.unitedlands.classes.commandhandlers.AdminCommandHandler;
import org.unitedlands.unitedlands.managers.TitleManager;
import org.unitedlands.unitedlands.managers.UnitedLandsDataManager;
import org.unitedlands.utils.United;

@UnitedSubCommand(
        parent = CmdAdminCountryTitle.class,
        name = "unequip",
        description = "Unequips a title of a country",
        usage = "/ula country title unequip <country> <title>",
        catchAll = true
)
public class CmdAdminCountryTitleUnequip extends AdminCommandHandler {

    @Override
    public List<String> handleTab(CommandSender sender, String[] args) {
        if (args.length == 1)
            return UnitedLandsDataManager.instance().getCountryNames();
        if (args.length == 2) {
            var country = UnitedLandsDataManager.instance().getCountry(args[0]);
            if (country != null)
                return TitleManager.instance().getTitleArguments(country.getEquippedTitles());
        }
        return null;
    }

    @Override
    public void handleCommand(CommandSender sender, String[] args) {

        if (args.length != 2) {
            sendUsage(sender);
            return;
        }

        var country = getCountry(sender, args[0]);
        if (country == null)
            return;

        var title = TitleManager.instance().resolveUniqueTitle(args[1]);
        if (title == null) {
            United.messenger().send(sender, "player.country.titles.unknown-title", args[1]);
            return;
        }

        if (!country.hasEquippedTitle(title)) {
            United.messenger().send(sender, "admin.country.title.not-equipped", country.getCleanName(),
                    TitleManager.instance().getTitleName(title));
            return;
        }

        TitleManager.instance().unequipTitle(country, title);

        United.messenger().send(sender, "admin.country.title.unequip-success",
                TitleManager.instance().getTitleName(title), country.getCleanName());
    }

}
