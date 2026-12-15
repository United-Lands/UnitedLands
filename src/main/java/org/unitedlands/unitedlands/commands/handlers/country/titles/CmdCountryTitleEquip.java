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
                    var active = TitleManager.instance().getActiveTitles(country);
                    return TitleManager.instance().getTitleArguments(country.getClaimedTitles().stream()
                            .filter(t -> !active.contains(t))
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

        if (TitleManager.instance().getActiveTitles(context.country()).contains(title)) {
            United.messenger().send(context.player(), "player.country.titles.already-equipped",
                    TitleManager.instance().getTitleName(title));
            return;
        }

        var cooldown = TitleManager.instance().getRemainingEquipCooldown(context.country());
        if (cooldown > 0L) {
            United.messenger().send(context.player(), "player.country.titles.equip-cooldown",
                    United.formatter().formatDuration(cooldown));
            return;
        }

        var replaced = TitleManager.instance().equipTitle(context.country(), title);

        if (replaced != null)
            United.messenger().send(context.player(), "player.country.titles.equipped-replaced",
                    TitleManager.instance().getTitleName(title), TitleManager.instance().getTitleName(replaced));
        else
            United.messenger().send(context.player(), "player.country.titles.equipped",
                    TitleManager.instance().getTitleName(title));
    }

}
