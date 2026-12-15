package org.unitedlands.unitedlands.commands.handlers.admin.settlement.attributes;

import java.util.List;

import org.bukkit.command.CommandSender;
import org.unitedlands.annotations.UnitedSubCommand;
import org.unitedlands.unitedlands.classes.GeopolAttributeScope;
import org.unitedlands.unitedlands.classes.commandhandlers.AdminCommandHandler;
import org.unitedlands.unitedlands.managers.GeopolAttributeManager;
import org.unitedlands.unitedlands.managers.UnitedLandsDataManager;
import org.unitedlands.utils.United;

@UnitedSubCommand(
        parent = CmdAdminSettlementAttributes.class,
        name = "set",
        description = "Sets the current value of a settlement attribute",
        usage = "/ula settlement attributes set <settlement_name> <attr_key> <value>"
)

public class CmdAdminSettlementAttributesSet extends AdminCommandHandler {

    @Override
    public List<String> handleTab(CommandSender sender, String[] args) {
        if (args.length == 1) {
            return UnitedLandsDataManager.instance().getSettlementNames();
        } else if (args.length == 2) {
            return GeopolAttributeManager.instance().getKeys(GeopolAttributeScope.SETTLEMENT).stream().toList();
        }
        return null;
    }

    @Override
    public void handleCommand(CommandSender sender, String[] args) {

        if (args.length != 3) {
            sendUsage(sender);
            return;
        }

        var settlement = getSettlement(sender, args[0]);
        if (settlement == null) {
            return;
        }

        var key = args[1];
        if (!settlement.hasAttribute(key)) {
            United.messenger().send(sender, "admin.settlement.setattribute.unknown-attribute", key);
            return;
        }

        double value;
        try {
            value = Double.parseDouble(args[2]);
        } catch (NumberFormatException ex) {
            United.messenger().send(sender, "general-errors.wrong-number-format", args[2]);
            return;
        }
        if (!Double.isFinite(value)) {
            United.messenger().send(sender, "general-errors.wrong-number-format", args[2]);
            return;
        }

        settlement.setAttributeValue(key, value);
        settlement.save();

        United.messenger().send(sender, "admin.settlement.setattribute.success", key, settlement.getCleanName(), value);
    }

}
