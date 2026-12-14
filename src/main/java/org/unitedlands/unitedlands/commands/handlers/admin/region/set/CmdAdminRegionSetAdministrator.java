package org.unitedlands.unitedlands.commands.handlers.admin.region.set;

import java.util.ArrayList;
import java.util.List;

import org.bukkit.command.CommandSender;
import org.unitedlands.annotations.UnitedSubCommand;
import org.unitedlands.unitedlands.classes.Citizen;
import org.unitedlands.unitedlands.classes.commandhandlers.AdminCommandHandler;
import org.unitedlands.unitedlands.classes.events.region.RegionPreAdministratorChangeEvent;
import org.unitedlands.unitedlands.managers.PlayerCacheManager;
import org.unitedlands.unitedlands.managers.UnitedLandsDataManager;
import org.unitedlands.unitedlands.utils.PreActionUtils;
import org.unitedlands.utils.United;

@UnitedSubCommand(
        parent = CmdAdminRegionSet.class,
        name = "administrator",
        description = "Sets or removes the administrator of a region",
        usage = "/ula region set administrator <region> <citizen|none>"
)
public class CmdAdminRegionSetAdministrator extends AdminCommandHandler {

    @Override
    public List<String> handleTab(CommandSender sender, String[] args) {
        switch (args.length) {
            case 1:
                return UnitedLandsDataManager.instance().getRegionNames();
            case 2:
                var options = new ArrayList<String>();
                options.add("none");
                var region = UnitedLandsDataManager.instance().getRegion(args[0]);
                if (region != null && region.hasCountry())
                    options.addAll(region.getCountry().getCitizens().stream().map(Citizen::getName).toList());
                return options;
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

        if (!region.hasCountry()) {
            United.messenger().send(sender, "admin.region.setadministrator.no-country", region.getCleanName());
            return;
        }

        var previousAdministrator = region.getAdministrator();

        if (args[1].equalsIgnoreCase("none")) {
            if (previousAdministrator == null) {
                United.messenger().send(sender, "admin.region.setadministrator.no-administrator", region.getCleanName());
                return;
            }

            if (!PreActionUtils.call(new RegionPreAdministratorChangeEvent(region, previousAdministrator, null, sender)))
                return;

            region.removeAdministrator();
            region.saveAndRender();
            PlayerCacheManager.instance().refreshMembershipsForRegion(region);

            United.messenger().send(sender, "admin.region.setadministrator.removed", region.getCleanName());
            return;
        }

        var citizen = getCitizen(sender, args[1]);
        if (citizen == null)
            return;

        if (!region.getCountry().equals(citizen.getCountry())) {
            United.messenger().send(sender, "admin.region.setadministrator.not-in-country", citizen.getName(), region.getCountry().getCleanName());
            return;
        }

        if (!PreActionUtils.call(new RegionPreAdministratorChangeEvent(region, previousAdministrator, citizen, sender)))
            return;

        region.setAdministrator(citizen);
        region.saveAndRender();
        PlayerCacheManager.instance().refreshMembershipsForRegion(region);

        United.messenger().send(sender, "admin.region.setadministrator.success", citizen.getName(), region.getCleanName());
    }

}
