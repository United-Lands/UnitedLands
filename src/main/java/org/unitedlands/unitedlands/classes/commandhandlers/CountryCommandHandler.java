package org.unitedlands.unitedlands.classes.commandhandlers;

import java.util.List;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.unitedlands.registrars.command.UnitedCommandExecutor;
import org.unitedlands.unitedlands.classes.Citizen;
import org.unitedlands.unitedlands.classes.Country;
import org.unitedlands.unitedlands.classes.configs.UnitedLandsConfig;
import org.unitedlands.unitedlands.managers.PermissionManager;
import org.unitedlands.unitedlands.managers.UnitedLandsDataManager;
import org.unitedlands.utils.United;

public class CountryCommandHandler implements UnitedCommandExecutor {

    public record CountryCommandHandlerContext(Player player, Citizen citizen,
            Country country) {
    }

    @Override
    public void handleCommand(CommandSender arg0, String[] arg1) {

    }

    @Override
    public List<String> handleTab(CommandSender arg0, String[] arg1) {
        return null;
    }

    protected CountryCommandHandlerContext validate(CommandSender sender, String permission) {

        var player = (Player) sender;

        if (!UnitedLandsConfig.get().general().worlds().contains(player.getLocation().getWorld().getName())) {
            United.messenger().send(player, "general-errors.wrong-world");
            return null;
        }

        var citizen = getCitizen(player);
        if (citizen == null)
            return null;
        var country = getCitizenCountry(citizen);
        if (country == null)
            return null;

        if (country.isBankrupt()) {
            United.messenger().send(player, "general-errors.country-bankrupt");
            return null;
        }

        if (permission != null)
            if (!hasPermission(permission, citizen))
                return null;

        return new CountryCommandHandlerContext(player, citizen, country);
    }

    protected boolean revalidate(CountryCommandHandlerContext context, String permission) {

        var country = context.country();
        if (UnitedLandsDataManager.instance().getCountry(country.getUuid()) != country
                || !country.equals(context.citizen().getCountry())) {
            United.messenger().send(context.player(), "confirmation.conditions-changed");
            return false;
        }

        if (country.isBankrupt()) {
            United.messenger().send(context.player(), "general-errors.country-bankrupt");
            return false;
        }

        if (permission != null && !hasPermission(permission, context.citizen()))
            return false;

        return true;
    }

    protected Citizen getCitizen(Player player) {
        var citizen = UnitedLandsDataManager.instance().getCitizen(player);
        if (citizen == null) {
            United.messenger().send(player, "general-errors.no-citizen-data", player.getName());
            return null;
        }
        return citizen;
    }

    protected Country getCitizenCountry(Citizen citizen) {
        if (citizen.getCountry() == null) {
            United.messenger().send((Player) citizen.getPlayer(), "general-errors.not-in-country");
            return null;
        }
        return citizen.getCountry();
    }

    protected boolean hasPermission(String permission, Citizen citizen) {
        if (!PermissionManager.instance().hasRankPermission(permission, citizen)) {
            United.messenger().send((Player) citizen.getPlayer(), "general-errors.no-country-permission", permission);
            return false;
        }
        return true;
    }

}
