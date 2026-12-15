package org.unitedlands.unitedlands.commands.handlers.admin.country.attributes;

import java.util.List;

import org.bukkit.command.CommandSender;
import org.unitedlands.annotations.UnitedSubCommand;
import org.unitedlands.unitedlands.classes.GeopolAttributeScope;
import org.unitedlands.unitedlands.classes.commandhandlers.AdminCommandHandler;
import org.unitedlands.unitedlands.managers.GeopolAttributeManager;
import org.unitedlands.unitedlands.managers.UnitedLandsDataManager;
import org.unitedlands.utils.United;

@UnitedSubCommand(
        parent = CmdAdminCountryAttributes.class,
        name = "set",
        description = "Sets the current value of a country attribute",
        usage = "/ula country attributes set <country_name> <attr_key> <value>"
)

public class CmdAdminCountryAttributesSet extends AdminCommandHandler {

    @Override
    public List<String> handleTab(CommandSender sender, String[] args) {
        if (args.length == 1) {
            return UnitedLandsDataManager.instance().getCountryNames();
        } else if (args.length == 2) {
            return GeopolAttributeManager.instance().getKeys(GeopolAttributeScope.COUNTRY).stream().toList();
        }
        return null;
    }

    @Override
    public void handleCommand(CommandSender sender, String[] args) {

        if (args.length != 3) {
            sendUsage(sender);
            return;
        }

        var country = getCountry(sender, args[0]);
        if (country == null) {
            return;
        }

        var key = args[1];
        if (!country.hasAttribute(key)) {
            United.messenger().send(sender, "admin.country.setattribute.unknown-attribute", key);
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

        country.setAttributeValue(key, value);
        country.save();

        United.messenger().send(sender, "admin.country.setattribute.success", key, country.getCleanName(), value);
    }

}
