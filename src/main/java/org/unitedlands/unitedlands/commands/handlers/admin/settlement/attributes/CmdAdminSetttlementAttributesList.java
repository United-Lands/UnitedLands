package org.unitedlands.unitedlands.commands.handlers.admin.settlement.attributes;

import org.bukkit.command.CommandSender;
import org.unitedlands.annotations.UnitedSubCommand;
import org.unitedlands.unitedlands.classes.commandhandlers.AdminCommandHandler;
import org.unitedlands.utils.United;

@UnitedSubCommand(
        parent = CmdAdminSettlementAttributes.class,
        name = "list",
        description = "Lists all settlement attribues",
        usage = "/ula settlement attributes list <settlement_name>"
)

public class CmdAdminSetttlementAttributesList extends AdminCommandHandler {

    @Override
    public void handleCommand(CommandSender sender, String[] args) {

        if (args.length != 1) {
            sendUsage(sender);
            return;
        }

        var settlement = getSettlement(sender, args[0]);
        if (settlement == null) {
            return;
        }

        for (var key : settlement.getAttributeKeys()) {
            var v = settlement.getAttribute(key);
            String entry = "<bold>" + key + "</bold> - Current value: " + v.getCurrentValue() + " | Daily change floor: " + v.getDailyChangeFloor() + " | Daily change ceiling: " + v.getDailyChangeCeiling() + " | Daily change: "
                    + v.getDailyChange();
            United.messenger().sendRaw(sender, entry);
        }
    }

}
