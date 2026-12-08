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
        name = "revoke",
        description = "Revokes a unique title from a country",
        usage = "/ula country title revoke <country> <title>",
        catchAll = true
)
public class CmdAdminCountryTitleRevoke extends AdminCommandHandler {

    @Override
    public List<String> handleTab(CommandSender sender, String[] args) {
        switch (args.length) {
            case 1:
                return UnitedLandsDataManager.instance().getCountryNames();
            case 2:
                var country = UnitedLandsDataManager.instance().getCountry(args[0]);
                if (country != null)
                    return TitleManager.instance().getTitleArguments(country.getClaimedTitles());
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
        if (title == null)
            title = args[1];

        var titleName = TitleManager.instance().getTitleName(title);
        if (!country.hasClaimedTitle(title)) {
            United.messenger().send(sender, "admin.country.title.not-held", country.getCleanName(), titleName);
            return;
        }

        TitleManager.instance().removeTitle(country, title);

        United.messenger().send(sender, "admin.country.title.revoke-success", titleName, country.getCleanName());
    }

}
