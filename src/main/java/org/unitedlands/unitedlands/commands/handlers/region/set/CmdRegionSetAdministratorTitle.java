package org.unitedlands.unitedlands.commands.handlers.region.set;

import org.bukkit.command.CommandSender;
import org.unitedlands.annotations.UnitedSubCommand;
import org.unitedlands.unitedlands.classes.commandhandlers.RegionCommandHandler;

import org.unitedlands.unitedlands.utils.ColorUtils;
import org.unitedlands.unitedlands.classes.configs.UnitedLandsConfig;
import org.unitedlands.utils.United;

@UnitedSubCommand(
        parent = CmdRegionSet.class,
        name = "admintitle",
        description = "Sets the administratator title of a region",
        usage = "/region set admintitle <title>",
        playerOnly = true
)
public class CmdRegionSetAdministratorTitle extends RegionCommandHandler {

    @Override
    public void handleCommand(CommandSender sender, String[] args) {

        if (args.length != 1) {
            sendUsage(sender);
            return;
        }

        var context = validate(sender, "region.setadministrator");
        if (context == null)
            return;

        if (args[0].equalsIgnoreCase("clear")) {
            context.region().setAdministratorTitle(null);
            context.region().saveAndRender();
        } else {
            if (ColorUtils.containsFormattingCharacters(args[0])) {
                United.messenger().send(context.player(), "general-errors.illegal-characters", ColorUtils.escapeMiniMessage(args[0]));
                return;
            }
            var maxLength = UnitedLandsConfig.get().general().maxTitleLength();
            if (args[0].length() > maxLength) {
                United.messenger().send(context.player(), "general-errors.text-too-long", String.valueOf(maxLength));
                return;
            }
            context.region().setAdministratorTitle(args[0]);
            context.region().saveAndRender();
        }

        var title = context.region().getAdministratorTitle();
        United.messenger().send(context.player(), "player.region.setadministratortitle.success", title != null ? title : "-");
    }

}
