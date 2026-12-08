package org.unitedlands.unitedlands.commands.handlers.admin.settlement.modifiers;

import java.util.Arrays;
import java.util.List;

import org.bukkit.command.CommandSender;
import org.unitedlands.annotations.UnitedSubCommand;
import org.unitedlands.unitedlands.classes.GeopolAttributeModifier;
import org.unitedlands.unitedlands.classes.GeopolAttributeModifier.Mode;
import org.unitedlands.unitedlands.classes.GeopolAttributeScope;
import org.unitedlands.unitedlands.classes.commandhandlers.AdminCommandHandler;
import org.unitedlands.unitedlands.managers.GeopolAttributeManager;
import org.unitedlands.unitedlands.managers.UnitedLandsDataManager;
import org.unitedlands.utils.United;

@UnitedSubCommand(
        parent = CmdAdminSettlementModifiers.class,
        name = "add",
        description = "Adds a settlement modifier",
        usage = "/ula settlement modifiers add <settlement_name> <attr_key> <mod_key> <mode> <value_mod> <daily_change_ceiling_mod> <daily_change_floor_mod> <daily_change_mod>",
        catchAll = true
)

public class CmdAdminSettlementModifiersAdd extends AdminCommandHandler {

    @Override
    public List<String> handleTab(CommandSender semder, String[] args) {
        if (args.length == 1) {
            return UnitedLandsDataManager.instance().getSettlementNames();
        } else if (args.length == 2) {
            return GeopolAttributeManager.instance().getKeys(GeopolAttributeScope.SETTLEMENT).stream().toList();
        } else if (args.length == 4) {
            return Arrays.stream(Mode.values()).map(Enum::toString).toList();
        }
        return null;
    }

    @Override
    public void handleCommand(CommandSender sender, String[] args) {

        if (args.length != 8) {
            sendUsage(sender);
            return;
        }

        var settlement = getSettlement(sender, args[0]);
        if (settlement == null) {
            return;
        }

        var mode = Mode.ADD;
        try {
            mode = Mode.valueOf(args[3]);
        } catch (Exception ex) {
            United.logger().warning("Not a valid attribute modifier mode: " + args[3]);
            return;
        }

        var valueMod = 0d;
        try {
            valueMod = Double.parseDouble(args[4]);
        } catch (Exception ex) {
            United.logger().warning("Invalid number: " + args[4]);
            return;
        }

        var dailyChangeCeilingMod = 0d;
        try {
            dailyChangeCeilingMod = Double.parseDouble(args[5]);
        } catch (Exception ex) {
            United.logger().warning("Invalid number: " + args[5]);
            return;
        }

        var dailyChangeFloorMod = 0d;
        try {
            dailyChangeFloorMod = Double.parseDouble(args[6]);
        } catch (Exception ex) {
            United.logger().warning("Invalid number: " + args[6]);
            return;
        }

        var dailyChangeMod = 0d;
        try {
            dailyChangeMod = Double.parseDouble(args[7]);
        } catch (Exception ex) {
            United.logger().warning("Invalid number: " + args[7]);
            return;
        }

        GeopolAttributeModifier attrModifier = new GeopolAttributeModifier(args[1], args[2], mode, valueMod, dailyChangeFloorMod, dailyChangeCeilingMod, dailyChangeMod);
        settlement.addAttributeModifier(attrModifier);
        settlement.save();

        United.messenger().send(sender, "admin.settlement.addmodifier.success", settlement.getCleanName());

    }

}
