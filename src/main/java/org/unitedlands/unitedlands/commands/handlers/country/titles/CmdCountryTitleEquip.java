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
        name = "equip",
        description = "Equips a country title",
        usage = "/country title equip <title>",
        playerOnly = true
)
public class CmdCountryTitleEquip extends CountryCommandHandler {

    @Override
    public List<String> handleTab(CommandSender sender, String[] args) {
        if (args.length == 1) {
            var citizen = getCitizen((Player) sender);
            if (citizen != null) {
                var country = getCitizenCountry(citizen);
                if (country != null) {
                    return TitleManager.instance().getTitleArguments(country.getClaimedTitles().stream()
                            .filter(t -> !t.equals(country.getEquippedTitle()))
                            .toList());
                }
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

        var context = validate(sender, "country.title.equip");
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

        TitleManager.instance().equipTitle(context.country(), title);

        United.messenger().send(context.player(), "player.country.titles.equipped", TitleManager.instance().getTitleName(title));
    }

}
