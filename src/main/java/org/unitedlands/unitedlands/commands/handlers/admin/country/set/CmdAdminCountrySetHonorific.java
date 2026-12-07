package org.unitedlands.unitedlands.commands.handlers.admin.country.set;

import java.util.List;

import org.bukkit.command.CommandSender;
import org.unitedlands.annotations.UnitedSubCommand;
import org.unitedlands.unitedlands.classes.commandhandlers.AdminCommandHandler;
import org.unitedlands.unitedlands.managers.UnitedLandsDataManager;
import org.unitedlands.unitedlands.utils.ColorUtils;
import org.unitedlands.unitedlands.utils.HonorificUtils;
import org.unitedlands.utils.United;

@UnitedSubCommand(
        parent = CmdAdminCountrySet.class,
        name = "honorific",
        description = "Sets the country honorific of a citizen",
        usage = "/ula country set honorific <player> <honorific|none>",
        catchAll = true
)
public class CmdAdminCountrySetHonorific extends AdminCommandHandler {

    @Override
    public void handleCommand(CommandSender sender, String[] args) {

        if (args.length < 2) {
            sendUsage(sender);
            return;
        }

        var citizen = getCitizen(sender, ColorUtils.escapeMiniMessage(args[0]));
        if (citizen == null)
            return;

        if (!citizen.hasCountry()) {
            United.messenger().send(sender, "admin.country.sethonorific.not-in-country", citizen.getName());
            return;
        }

        var input = HonorificUtils.join(args, 1);

        if (HonorificUtils.isClear(input)) {
            citizen.setCountryHonorific(null);
            citizen.save();
            United.messenger().send(sender, "admin.country.sethonorific.cleared", citizen.getName());
            return;
        }

        var honorific = HonorificUtils.parse(sender, input, true);
        if (honorific == null)
            return;

        citizen.setCountryHonorific(honorific);
        citizen.save();

        United.messenger().send(sender, "admin.country.sethonorific.success", citizen.getName(), honorific);
    }

    @Override
    public List<String> handleTab(CommandSender sender, String[] args) {
        if (args.length == 1)
            return UnitedLandsDataManager.instance().getCitizenNames();
        if (args.length == 2)
            return List.of("none");
        return null;
    }

}
