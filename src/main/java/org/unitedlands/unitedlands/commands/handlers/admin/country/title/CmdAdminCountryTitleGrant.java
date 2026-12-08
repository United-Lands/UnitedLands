package org.unitedlands.unitedlands.commands.handlers.admin.country.title;

import java.util.List;

import org.bukkit.command.CommandSender;
import org.unitedlands.annotations.UnitedSubCommand;
import org.unitedlands.unitedlands.classes.commandhandlers.AdminCommandHandler;
import org.unitedlands.unitedlands.classes.configs.UnitedLandsTitlesConfig;
import org.unitedlands.unitedlands.managers.TitleManager;
import org.unitedlands.unitedlands.managers.UnitedLandsDataManager;
import org.unitedlands.utils.United;

@UnitedSubCommand(
        parent = CmdAdminCountryTitle.class,
        name = "grant",
        description = "Grants a unique title to a country",
        usage = "/ula country title grant <country> <title>",
        catchAll = true
)
public class CmdAdminCountryTitleGrant extends AdminCommandHandler {

    @Override
    public List<String> handleTab(CommandSender sender, String[] args) {
        switch (args.length) {
            case 1:
                return UnitedLandsDataManager.instance().getCountryNames();
            case 2:
                var holders = TitleManager.instance().getUniqueTitleHolders();
                return TitleManager.instance().getTitleArguments(UnitedLandsTitlesConfig.get().uniqueTitles().keys().stream()
                        .filter(t -> !holders.containsKey(t))
                        .toList());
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

        var titleName = TitleManager.instance().getTitleName(title);
        var holder = TitleManager.instance().getUniqueTitleHolder(title);
        if (holder != null && holder.equals(country)) {
            United.messenger().send(sender, "admin.country.title.already-held", country.getCleanName(), titleName);
            return;
        }
        if (holder != null) {
            United.messenger().send(sender, "admin.country.title.held-by-other", titleName, holder.getCleanName());
            return;
        }

        TitleManager.instance().grantTitle(country, title);

        United.messenger().send(sender, "admin.country.title.grant-success", titleName, country.getCleanName());
    }

}
