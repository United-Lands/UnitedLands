package org.unitedlands.unitedlands.commands.handlers.admin.settlement.set;

import java.util.List;

import org.bukkit.command.CommandSender;
import org.unitedlands.annotations.UnitedSubCommand;
import org.unitedlands.unitedlands.classes.commandhandlers.AdminCommandHandler;
import org.unitedlands.unitedlands.managers.UnitedLandsDataManager;
import org.unitedlands.utils.United;

@UnitedSubCommand(
        parent = CmdAdminSettlementSet.class,
        name = "taxes",
        description = "Sets the citizen tax of a settlement",
        usage = "/ula settlement set taxes <settlement_name> <percentage>"
)
public class CmdAdminSettlementSetTaxes extends AdminCommandHandler {

    @Override
    public void handleCommand(CommandSender sender, String[] args) {

        if (args.length != 2) {
            sendUsage(sender);
            return;
        }

        var settlement = getSettlement(sender, args[0]);
        if (settlement == null)
            return;

        double value;
        try {
            value = Double.parseDouble(args[1]);
        } catch (NumberFormatException ex) {
            United.messenger().send(sender, "general-errors.wrong-number-format", args[1]);
            return;
        }

        if (!Double.isFinite(value)) {
            United.messenger().send(sender, "general-errors.wrong-number-format", args[1]);
            return;
        }

        var minTax = settlement.getMinTaxPercent();
        if (value < minTax) {
            United.messenger().send(sender, "admin.settlement.settax.below-min", String.format("%.2f%%", minTax));
            return;
        }
        var maxTax = settlement.getMaxTaxPercent();
        if (value > maxTax) {
            United.messenger().send(sender, "admin.settlement.settax.above-max", String.format("%.2f%%", maxTax));
            return;
        }

        settlement.setTax((float) (value / 100.0));
        settlement.save();

        United.messenger().send(sender, "admin.settlement.settax.success", settlement.getCleanName(), String.format("%.2f%%", value));
    }

    @Override
    public List<String> handleTab(CommandSender sender, String[] args) {
        if (args.length == 1)
            return UnitedLandsDataManager.instance().getSettlementNames();
        return null;
    }

}
