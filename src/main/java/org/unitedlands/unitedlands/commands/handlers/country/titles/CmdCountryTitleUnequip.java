package org.unitedlands.unitedlands.commands.handlers.country.titles;

import java.util.List;

import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.unitedlands.annotations.UnitedSubCommand;
import org.unitedlands.unitedlands.classes.commandhandlers.CountryCommandHandler;
import org.unitedlands.unitedlands.managers.TitleManager;
import org.unitedlands.utils.United;

@UnitedSubCommand(
        parent = CmdCountryTitle.class,
        name = "unequip",
        description = "Unequips a country title",
        usage = "/country title unequip <title>",
        playerOnly = true
)
public class CmdCountryTitleUnequip extends CountryCommandHandler {

    @Override
    public List<String> handleTab(CommandSender sender, String[] args) {
        if (args.length == 1) {
            var citizen = getCitizen((Player) sender);
            if (citizen != null) {
                var country = getCitizenCountry(citizen);
                if (country != null)
                    return TitleManager.instance().getTitleArguments(TitleManager.instance().getActiveTitles(country));
            }
        }
        return null;
    }

    @Override
    public void handleCommand(CommandSender sender, String[] args) {

        if (args.length != 1) {
            sendUsage(sender);
            return;
        }

        var context = validate(sender, "country.title.unequip");
        if (context == null)
            return;

        var title = TitleManager.instance().resolveUniqueTitle(args[0]);
        if (title == null) {
            United.messenger().send(sender, "player.country.titles.unknown-title", args[0]);
            return;
        }

        if (!context.country().hasEquippedTitle(title)) {
            United.messenger().send(context.player(), "player.country.titles.not-equipped",
                    TitleManager.instance().getTitleName(title));
            return;
        }

        TitleManager.instance().unequipTitle(context.country(), title);

        United.messenger().send(context.player(), "player.country.titles.unequipped",
                TitleManager.instance().getTitleName(title));
    }

}
