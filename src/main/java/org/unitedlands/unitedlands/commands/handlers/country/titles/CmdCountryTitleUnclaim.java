package org.unitedlands.unitedlands.commands.handlers.country.titles;

import java.util.List;

import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.unitedlands.annotations.UnitedSubCommand;
import org.unitedlands.unitedlands.classes.Confirmation;
import org.unitedlands.unitedlands.classes.commandhandlers.CountryCommandHandler;
import org.unitedlands.unitedlands.managers.TitleManager;
import org.unitedlands.utils.United;

@UnitedSubCommand(
        parent = CmdCountryTitle.class,
        name = "unclaim",
        description = "Gives up a claimed country title",
        usage = "/country title unclaim <title>",
        playerOnly = true
)
public class CmdCountryTitleUnclaim extends CountryCommandHandler {

    @Override
    public List<String> handleTab(CommandSender sender, String[] args) {
        if (args.length == 1) {
            var citizen = getCitizen((Player) sender);
            if (citizen != null) {
                var country = getCitizenCountry(citizen);
                if (country != null)
                    return TitleManager.instance().getTitleArguments(country.getClaimedTitles());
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

        var context = validate(sender, "country.title.unclaim");
        if (context == null)
            return;

        var title = TitleManager.instance().resolveUniqueTitle(args[0]);
        if (title == null) {
            United.messenger().send(sender, "player.country.titles.unknown-title", args[0]);
            return;
        }

        if (!context.country().hasClaimedTitle(title)) {
            United.messenger().send(context.player(), "player.country.titles.not-owned");
            return;
        }

        var titleName = TitleManager.instance().getTitleName(title);

        new Confirmation("title-unclaim")
                .setValidator(() -> {
                    if (!revalidate(context, "country.title.unclaim"))
                        return false;
                    if (!context.country().hasClaimedTitle(title)) {
                        United.messenger().send(context.player(), "confirmation.conditions-changed");
                        return false;
                    }
                    return true;
                })
                .setRunnable(() -> {
                    TitleManager.instance().removeTitle(context.country(), title);
                    United.messenger().broadcast("player.country.titles.unclaimed-broadcast",
                            context.country().getCleanName(), titleName);
                })
                .setTitle(United.messenger().get("player.country.titles.unclaim-confirm", titleName))
                .setSender(context.player())
                .setReceiver(context.player())
                .send();
    }

}
