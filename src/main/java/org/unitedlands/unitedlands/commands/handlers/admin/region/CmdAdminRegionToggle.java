package org.unitedlands.unitedlands.commands.handlers.admin.region;

import java.util.List;

import org.bukkit.command.CommandSender;
import org.unitedlands.annotations.UnitedSubCommand;
import org.unitedlands.unitedlands.classes.commandhandlers.AdminCommandHandler;
import org.unitedlands.unitedlands.managers.UnitedLandsDataManager;
import org.unitedlands.utils.United;

@UnitedSubCommand(
        parent = CmdAdminRegion.class,
        name = "toggle",
        description = "Sets region toggles",
        usage = "/ula region toggle <region> <toggle> <on|off>",
        catchAll = true
)
public class CmdAdminRegionToggle extends AdminCommandHandler {

    List<String> fields = List.of("pvp", "monsters", "animals", "fire", "explosions");
    List<String> switches = List.of("on", "off");

    @Override
    public List<String> handleTab(CommandSender sender, String[] args) {
        switch (args.length) {
            case 1:
                return UnitedLandsDataManager.instance().getRegionNames();
            case 2:
                return fields;
            case 3:
                return switches;
            default:
                return null;
        }
    }

    @Override
    public void handleCommand(CommandSender sender, String[] args) {

        if (args.length != 3) {
            sendUsage(sender);
            return;
        }

        var region = getRegion(sender, args[0]);
        if (region == null)
            return;

        boolean enable = args[2].equalsIgnoreCase("on");

        switch (args[1]) {
            case "pvp":
                region.setAllowPvp(enable);
                break;
            case "monsters":
                region.setAllowMonsters(enable);
                break;
            case "animals":
                region.setAllowAnimals(enable);
                break;
            case "fire":
                region.setAllowFire(enable);
                break;
            case "explosions":
                region.setAllowExplosions(enable);
                break;
            default:
                United.messenger().send(sender, "admin.region.toggle.unknown-toggle", args[1]);
                return;
        }

        region.saveAndRender();

        United.messenger().send(sender, "admin.region.toggle.success",
                region.getCleanName(), args[1], enable ? "<green>on</green>" : "<red>off</red>");
    }

}
