package org.unitedlands.unitedlands.commands.handlers.country.titles;

import java.util.List;

import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.unitedlands.annotations.UnitedSubCommand;
import org.unitedlands.registrars.command.UnitedCommandExecutor;
import org.unitedlands.unitedlands.classes.GeopolAttributeScope;
import org.unitedlands.unitedlands.classes.configs.UnitedLandsTitlesConfig;
import org.unitedlands.unitedlands.managers.TitleManager;
import org.unitedlands.unitedlands.managers.UnitedLandsDataManager;
import org.unitedlands.unitedlands.utils.GeopolModifierFormatter;
import org.unitedlands.utils.United;

@UnitedSubCommand(
        parent = CmdCountryTitle.class,
        name = "info",
        description = "Shows country title information",
        usage = "/country title info <title>",
        playerOnly = true
)
public class CmdCountryTitleInfo implements UnitedCommandExecutor {

    @Override
    public List<String> handleTab(CommandSender sender, String[] args) {
        if (args.length == 1)
            return TitleManager.instance().getTitleArguments(UnitedLandsTitlesConfig.get().uniqueTitles().keys());
        return null;
    }

    @Override
    public void handleCommand(CommandSender sender, String[] args) {

        if (args.length != 1) {
            sendUsage(sender);
            return;
        }

        var title = TitleManager.instance().resolveUniqueTitle(args[0]);
        if (title == null) {
            United.messenger().send(sender, "player.country.titles.unknown-title", args[0]);
            return;
        }
        var titleConfig = UnitedLandsTitlesConfig.get().uniqueTitles().get(title);

        United.messenger().send(sender, "player.country.titles.info-header", false,
                TitleManager.instance().getTitleName(title));
        United.messenger().send(sender, "player.country.titles.info-tier", false, String.valueOf(titleConfig.tier()));
        United.messenger().send(sender, "player.country.titles.info-description", false, titleConfig.description());
        United.messenger().send(sender, "player.country.titles.style-preview", false,
                TitleManager.instance().styleCountryName(title, getPreviewName(sender, title)));

        var effectLines = GeopolModifierFormatter.describe(sender, GeopolAttributeScope.COUNTRY,
                TitleManager.instance().getTitleModifiers(title));
        if (effectLines.isEmpty())
            return;

        United.messenger().send(sender, "player.country.titles.effects-header", false, titleConfig.effectsName());
        for (var line : effectLines)
            United.messenger().send(sender, "player.country.titles.effects-entry", false, line);
    }

    private String getPreviewName(CommandSender sender, String title) {
        var holder = TitleManager.instance().getUniqueTitleHolder(title);
        if (holder != null)
            return holder.getCleanName();

        if (sender instanceof Player player) {
            var citizen = UnitedLandsDataManager.instance().getCitizen(player.getUniqueId());
            if (citizen != null && citizen.hasCountry())
                return citizen.getCountry().getCleanName();
        }

        return TitleManager.instance().getTitleName(title);
    }

}
