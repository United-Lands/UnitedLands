package org.unitedlands.unitedlands.commands.handlers.admin.country.set;

import java.util.List;

import org.bukkit.command.CommandSender;
import org.unitedlands.annotations.UnitedSubCommand;
import org.unitedlands.unitedlands.classes.commandhandlers.AdminCommandHandler;
import org.unitedlands.unitedlands.classes.configs.UnitedLandsConfig;
import org.unitedlands.unitedlands.managers.UnitedLandsDataManager;
import org.unitedlands.utils.United;

@UnitedSubCommand(
        parent = CmdAdminCountrySet.class,
        name = "taxes",
        description = "Sets the tax a country collects from its settlements",
        usage = "/ula country set taxes <country_name> <percentage>"
)
public class CmdAdminCountrySetTaxes extends AdminCommandHandler {

    @Override
    public void handleCommand(CommandSender sender, String[] args) {

        if (args.length != 2) {
            sendUsage(sender);
            return;
        }

        var country = getCountry(sender, args[0]);
        if (country == null)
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

        if (value > 1.0)
            value /= 100.0;

        var taxSettings = UnitedLandsConfig.get().economy().taxes().get("country");
        if (value < taxSettings.minPercent()) {
            United.messenger().send(sender, "admin.country.settax.below-min", String.format("%.2f%%", taxSettings.minPercent() * 100));
            return;
        }
        if (value > taxSettings.maxPercent()) {
            United.messenger().send(sender, "admin.country.settax.above-max", String.format("%.2f%%", taxSettings.maxPercent() * 100));
            return;
        }

        country.setTax((float) value);
        country.save();

        United.messenger().send(sender, "admin.country.settax.success", country.getCleanName(), String.format("%.2f%%", value * 100));
    }

    @Override
    public List<String> handleTab(CommandSender sender, String[] args) {
        if (args.length == 1)
            return UnitedLandsDataManager.instance().getCountryNames();
        return null;
    }

}
