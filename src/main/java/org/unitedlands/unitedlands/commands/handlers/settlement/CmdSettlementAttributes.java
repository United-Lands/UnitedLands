package org.unitedlands.unitedlands.commands.handlers.settlement;

import java.util.List;

import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.unitedlands.annotations.UnitedSubCommand;
import org.unitedlands.unitedlands.classes.Settlement;
import org.unitedlands.unitedlands.classes.commandhandlers.SettlementCommandHandler;
import org.unitedlands.unitedlands.managers.UnitedLandsDataManager;
import org.unitedlands.utils.United;

@UnitedSubCommand(
        parent = CmdSettlement.class,
        name = "attributes",
        description = "Shows attributes of a settlement",
        usage = "/settlement attributes [settlement_name]",
        playerOnly = true
)
public class CmdSettlementAttributes extends SettlementCommandHandler {

    @Override
    public List<String> handleTab(CommandSender sender, String[] args) {
        if (args.length == 1)
            return UnitedLandsDataManager.instance().getSettlementNames();
        return null;
    }

    @Override
    public void handleCommand(CommandSender sender, String[] args) {

        var player = (Player) sender;
        var citizen = getCitizen(player);
        if (citizen == null)
            return;

        Settlement settlement = null;
        if (args.length == 0) {
            settlement = getCitizenSettlement(citizen);
            if (settlement == null)
                return;
        } else if (args.length >= 1) {
            settlement = UnitedLandsDataManager.instance().getSettlement(args[0]);
            if (settlement == null) {
                return;
            }
        }

        United.messenger().send(player, "player.settlement.attributes.header", false, settlement.getCleanName());

        var shown = 0;
        var keys = settlement.getAttributeKeys();
        for (var key : keys) {

            var attribute = settlement.getModifiedAttribute(key);
            if (attribute.getCurrentValue() == 0d && attribute.getDailyChange() == 0d)
                continue;

            String valueStr = String.format("%.2f", attribute.getCurrentValue());
            if (attribute.getDailyChange() != 0d) 
                valueStr += " (" + String.format("%.2f", attribute.getDailyChange()) + "/d)";

            United.messenger().send(player, "player.settlement.attributes.entry", false, attribute.getDisplayName(player), valueStr);
            shown++;
        }

        if (shown == 0)
            United.messenger().send(player, "player.settlement.attributes.empty", false);

    }
}
