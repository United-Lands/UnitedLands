package org.unitedlands.unitedlands.commands.handlers.country.set;

import org.unitedlands.unitedlands.utils.NameUtils;
import org.bukkit.command.CommandSender;
import org.unitedlands.annotations.UnitedSubCommand;
import org.unitedlands.unitedlands.classes.commandhandlers.CountryCommandHandler;
import org.unitedlands.unitedlands.utils.ColorUtils;
import org.unitedlands.utils.United;

@UnitedSubCommand(
        parent = CmdCountrySet.class,
        name = "name",
        description = "Sets the country name",
        usage = "/country set name <new_name>",
        playerOnly = true
)
public class CmdCountrySetName extends CountryCommandHandler {

    @Override
    public void handleCommand(CommandSender sender, String[] args) {

        if (args.length != 1) {
            sendUsage(sender);
            return;
        }

        var context = validate(sender, "country.setname");
        if (context == null)
            return;

        if (ColorUtils.containsColourCharacters(args[0])) {
            United.messenger().send(sender, "general-errors.illegal-characters", ColorUtils.escapeMiniMessage(args[0]));
            return;
        }

        var cleanedName = ColorUtils.stripAllColors(args[0]);

        // Check for titles in the country name and prevent titles that have higher
        // region requirements than the country's current region count
        if (!NameUtils.checkCountryName(sender, cleanedName, context.country(), context.country().getHighestTitleTier()))
            return;


        context.country().setName(cleanedName);
        context.country().saveAndRender();

        United.messenger().send(context.player(), "player.country.setname.success", context.country().getCleanName());
    }

}
