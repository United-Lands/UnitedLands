package org.unitedlands.unitedlands.commands.handlers.admin.region;

import java.util.List;

import org.bukkit.command.CommandSender;
import org.unitedlands.annotations.UnitedSubCommand;
import org.unitedlands.unitedlands.classes.LocationMembership;
import org.unitedlands.unitedlands.classes.commandhandlers.AdminCommandHandler;
import org.unitedlands.unitedlands.managers.UnitedLandsDataManager;
import org.unitedlands.utils.United;

@UnitedSubCommand(
        parent = CmdAdminRegion.class,
        name = "permission",
        description = "Sets region permissions",
        usage = "/ula region permission <region> <permission> <group> <on|off>",
        catchAll = true
)
public class CmdAdminRegionPermission extends AdminCommandHandler {

    List<String> permissions = List.of("break", "place", "containers", "switch", "block_use", "interact");
    List<String> memberships = List.of("region_residents", "country_residents", "foreigners");
    List<String> switches = List.of("on", "off");

    @Override
    public List<String> handleTab(CommandSender sender, String[] args) {
        switch (args.length) {
            case 1:
                return UnitedLandsDataManager.instance().getRegionNames();
            case 2:
                return permissions;
            case 3:
                return memberships;
            case 4:
                return switches;
            default:
                return null;
        }
    }

    @Override
    public void handleCommand(CommandSender sender, String[] args) {

        if (args.length != 4) {
            sendUsage(sender);
            return;
        }

        var region = getRegion(sender, args[0]);
        if (region == null)
            return;

        int membership = 0;
        switch (args[2]) {
            case "region_residents":
                membership = LocationMembership.REGION_RESIDENT;
                break;
            case "country_residents":
                membership = LocationMembership.COUNTRY_RESIDENT;
                break;
            case "foreigners":
                membership = LocationMembership.FOREIGNER;
                break;
            default:
                United.messenger().send(sender, "admin.region.permission.unknown-membership", args[2]);
                return;
        }

        boolean add = args[3].equalsIgnoreCase("on");

        int p = 0;
        switch (args[1]) {
            case "break":
                p = region.getBreakPermissions();
                region.setBreakPermissions(add ? p | membership : p & ~membership);
                break;
            case "place":
                p = region.getPlacePermissions();
                region.setPlacePermissions(add ? p | membership : p & ~membership);
                break;
            case "containers":
                p = region.getContainerPermissions();
                region.setContainerPermissions(add ? p | membership : p & ~membership);
                break;
            case "switch":
                p = region.getSwitchPermissions();
                region.setSwitchPermissions(add ? p | membership : p & ~membership);
                break;
            case "block_use":
                p = region.getBlockUsePermissions();
                region.setBlockUsePermissions(add ? p | membership : p & ~membership);
                break;
            case "interact":
                p = region.getInteractPermissions();
                region.setInteractPermissions(add ? p | membership : p & ~membership);
                break;
            default:
                United.messenger().send(sender, "admin.region.permission.unknown-permission", args[1]);
                return;
        }

        region.saveAndRender();

        United.messenger().send(sender, "admin.region.permission.success",
                region.getCleanName(), args[1], args[2], add ? "<green>on</green>" : "<red>off</red>");
    }

}
