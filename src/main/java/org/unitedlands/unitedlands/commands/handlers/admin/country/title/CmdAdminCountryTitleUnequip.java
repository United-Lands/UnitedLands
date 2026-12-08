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
        description = "Unequips the current title of a country",
        usage = "/ula country title unequip <country>",
        catchAll = true
)
public class CmdAdminCountryTitleUnequip extends AdminCommandHandler {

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

        var country = getCountry(sender, args[0]);
        if (country == null)
            return;

        var equippedTitle = country.getEquippedTitle();
        if (equippedTitle == null) {
            United.messenger().send(sender, "admin.country.title.none-equipped", country.getCleanName());
            return;
        }

        TitleManager.instance().unequipTitle(country);

        United.messenger().send(sender, "admin.country.title.unequip-success",
                TitleManager.instance().getTitleName(equippedTitle), country.getCleanName());
    }

}
