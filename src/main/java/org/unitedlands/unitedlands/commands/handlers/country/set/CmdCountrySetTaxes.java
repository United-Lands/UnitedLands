package org.unitedlands.unitedlands.commands.handlers.country.set;

import java.util.List;
import org.bukkit.command.CommandSender;
import org.unitedlands.annotations.UnitedSubCommand;
import org.unitedlands.unitedlands.classes.commandhandlers.CountryCommandHandler;
import org.unitedlands.utils.United;

@UnitedSubCommand(
        parent = CmdCountrySet.class,
        name = "taxes",
        description = "Sets the country taxes",
        usage = "/country set taxes <percentage>",
        playerOnly = true
)
public class CmdCountrySetTaxes extends CountryCommandHandler {

    @Override
    public void handleCommand(CommandSender sender, String[] args) {

        if (args.length != 1) {
            sendUsage(sender);
            return;
        }

        var context = validate(sender, "country.settaxes");
        if (context == null)
            return;

        double value = 0.0f;
        try {
            value = Double.parseDouble(args[0]);
        } catch (NumberFormatException ex) {
            United.messenger().send(context.player(), "general-errors.wrong-number-format", args[0]);
            return;
        }

        if (!Double.isFinite(value)) {
            United.messenger().send(context.player(), "general-errors.wrong-number-format", args[0]);
            return;
        }

        var minTax = context.country().getMinTaxPercent();
        var maxTax = context.country().getMaxTaxPercent();
        if (value < minTax) {
            United.messenger().send(context.player(), "player.country.settax.below-min", String.format("%.2f%%", minTax));
            value = minTax;
        } else if (value > maxTax) {
            United.messenger().send(context.player(), "player.country.settax.above-max", String.format("%.2f%%", maxTax));
            value = maxTax;
        }

        context.country().setTax((float) (value / 100.0));
        context.country().save();

        United.messenger().send(context.player(), "player.country.settax.success", context.country().getCleanName(), String.format("%.2f%%", value));
    }

    @Override
    public List<String> handleTab(CommandSender sender, String[] args) {
        return null;
    }

}
