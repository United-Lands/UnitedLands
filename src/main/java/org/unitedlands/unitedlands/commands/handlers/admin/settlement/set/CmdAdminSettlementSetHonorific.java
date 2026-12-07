package org.unitedlands.unitedlands.commands.handlers.admin.settlement.set;

import java.util.List;

import org.bukkit.command.CommandSender;
import org.unitedlands.annotations.UnitedSubCommand;
import org.unitedlands.unitedlands.classes.commandhandlers.AdminCommandHandler;
import org.unitedlands.unitedlands.managers.UnitedLandsDataManager;
import org.unitedlands.unitedlands.utils.ColorUtils;
import org.unitedlands.unitedlands.utils.HonorificUtils;
import org.unitedlands.utils.United;

@UnitedSubCommand(
        parent = CmdAdminSettlementSet.class,
        name = "honorific",
        description = "Sets the settlement honorific of a citizen",
        usage = "/ula settlement set honorific <player> <honorific|none>",
        catchAll = true
)
public class CmdAdminSettlementSetHonorific extends AdminCommandHandler {

    @Override
    public void handleCommand(CommandSender sender, String[] args) {

        if (args.length < 2) {
            sendUsage(sender);
            return;
        }

        var citizen = getCitizen(sender, ColorUtils.escapeMiniMessage(args[0]));
        if (citizen == null)
            return;

        if (!citizen.hasSettlement()) {
            United.messenger().send(sender, "admin.settlement.sethonorific.not-in-settlement", citizen.getName());
            return;
        }

        var input = HonorificUtils.join(args, 1);

        if (HonorificUtils.isClear(input)) {
            citizen.setSettlementHonorific(null);
            citizen.save();
            United.messenger().send(sender, "admin.settlement.sethonorific.cleared", citizen.getName());
            return;
        }

        var honorific = HonorificUtils.parse(sender, input, true);
        if (honorific == null)
            return;

        citizen.setSettlementHonorific(honorific);
        citizen.save();

        United.messenger().send(sender, "admin.settlement.sethonorific.success", citizen.getName(), honorific);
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
