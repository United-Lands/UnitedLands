package org.unitedlands.unitedlands.commands.handlers.admin.region.set;

import java.util.List;

import org.bukkit.command.CommandSender;
import org.unitedlands.annotations.UnitedSubCommand;
import org.unitedlands.unitedlands.classes.commandhandlers.AdminCommandHandler;
import org.unitedlands.unitedlands.classes.configs.UnitedLandsConfig;
import org.unitedlands.unitedlands.managers.UnitedLandsDataManager;
import org.unitedlands.unitedlands.utils.ColorUtils;
import org.unitedlands.utils.United;

@UnitedSubCommand(
        parent = CmdAdminRegionSet.class,
        name = "admintitle",
        description = "Sets the administrator title of a region",
        usage = "/ula region set admintitle <region> <title|clear>"
)
public class CmdAdminRegionSetAdministratorTitle extends AdminCommandHandler {

    @Override
    public List<String> handleTab(CommandSender sender, String[] args) {
        switch (args.length) {
            case 1:
                return UnitedLandsDataManager.instance().getRegionNames();
            case 2:
                return List.of("clear");
            default:
                return null;
        }
    }

    @Override
    public void handleCommand(CommandSender sender, String[] args) {

        if (args.length != 2) {
            sendUsage(sender);
            return;
        }

        var region = getRegion(sender, args[0]);
        if (region == null)
            return;

        if (args[1].equalsIgnoreCase("clear")) {
            region.setAdministratorTitle(null);
        } else {
            if (ColorUtils.containsFormattingCharacters(args[1])) {
                United.messenger().send(sender, "general-errors.illegal-characters", ColorUtils.escapeMiniMessage(args[1]));
                return;
            }
            var maxLength = UnitedLandsConfig.get().general().maxTitleLength();
            if (args[1].length() > maxLength) {
                United.messenger().send(sender, "general-errors.text-too-long", String.valueOf(maxLength));
                return;
            }
            region.setAdministratorTitle(args[1]);
        }

        region.saveAndRender();

        var title = region.getAdministratorTitle();
        United.messenger().send(sender, "admin.region.setadministratortitle.success", region.getCleanName(), title != null ? title : "-");
    }

}
