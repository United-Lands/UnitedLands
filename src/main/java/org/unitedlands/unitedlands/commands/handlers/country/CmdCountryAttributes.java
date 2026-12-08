package org.unitedlands.unitedlands.commands.handlers.country;

import java.text.DecimalFormat;
import java.util.List;

import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.unitedlands.annotations.UnitedSubCommand;
import org.unitedlands.unitedlands.classes.Country;
import org.unitedlands.unitedlands.classes.commandhandlers.CountryCommandHandler;
import org.unitedlands.unitedlands.managers.UnitedLandsDataManager;
import org.unitedlands.utils.United;

@UnitedSubCommand(
        parent = CmdCountry.class,
        name = "attributes",
        description = "Shows attributes of a country",
        usage = "/country attributes [country_name]",
        playerOnly = true
)
public class CmdCountryAttributes extends CountryCommandHandler {

    @Override
    public List<String> handleTab(CommandSender sender, String[] args) {
        if (args.length == 1)
            return UnitedLandsDataManager.instance().getCountryNames();
        return null;
    }

    @Override
    public void handleCommand(CommandSender sender, String[] args) {

        var player = (Player) sender;
        var citizen = getCitizen(player);
        if (citizen == null)
            return;

        Country country = null;
        if (args.length == 0) {
            country = getCitizenCountry(citizen);
            if (country == null)
                return;
        } else if (args.length >= 1) {
            country = UnitedLandsDataManager.instance().getCountry(args[0]);
            if (country == null) {
                return;
            }
        }

        United.messenger().send(player, "player.country.attributes.header", false, country.getCleanName());

        var shown = 0;
        DecimalFormat f = new DecimalFormat("0.##");
        var keys = country.getAttributeKeys();
        for (var key : keys) {

            var attribute = country.getModifiedAttribute(key);
            if (attribute.getCurrentValue() == 0d && attribute.getDailyChange() == 0d)
                continue;

            String valueStr = f.format(attribute.getCurrentValue());
            if (attribute.getDailyChange() != 0d)
                valueStr += " (" + f.format(attribute.getDailyChange()) + "/d)";

            United.messenger().send(player, "player.country.attributes.entry", false, attribute.getDisplayName(player), valueStr);
            shown++;
        }

        if (shown == 0)
            United.messenger().send(player, "player.country.attributes.empty", false);

    }
}
