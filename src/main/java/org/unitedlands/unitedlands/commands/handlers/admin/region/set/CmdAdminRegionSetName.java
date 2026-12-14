package org.unitedlands.unitedlands.commands.handlers.admin.region.set;

import java.util.List;

import org.bukkit.command.CommandSender;
import org.unitedlands.annotations.UnitedSubCommand;
import org.unitedlands.unitedlands.classes.commandhandlers.AdminCommandHandler;
import org.unitedlands.unitedlands.managers.UnitedLandsDataManager;
import org.unitedlands.unitedlands.utils.NameUtils;
import org.unitedlands.utils.United;

@UnitedSubCommand(
        parent = CmdAdminRegionSet.class,
        name = "name",
        description = "Sets the name of a region",
        usage = "/ula region set name <region> <new_name>"
)
public class CmdAdminRegionSetName extends AdminCommandHandler {

    @Override
    public List<String> handleTab(CommandSender sender, String[] args) {
        if (args.length == 1)
            return UnitedLandsDataManager.instance().getRegionNames();
        return null;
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

        if (!NameUtils.checkName(sender, args[1]))
            return;

        var oldName = region.getCleanName();

        region.setName(args[1]);
        region.saveAndRender();

        United.messenger().send(sender, "admin.region.setname.success", oldName, region.getCleanName());
    }

}
