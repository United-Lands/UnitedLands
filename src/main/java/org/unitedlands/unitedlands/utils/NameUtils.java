package org.unitedlands.unitedlands.utils;

import org.unitedlands.unitedlands.classes.Country;
import org.unitedlands.unitedlands.classes.Settlement;
import org.unitedlands.unitedlands.classes.configs.UnitedLandsConfig;
import org.unitedlands.unitedlands.managers.TitleManager;
import org.unitedlands.unitedlands.managers.UnitedLandsDataManager;
import org.unitedlands.utils.United;

import net.kyori.adventure.audience.Audience;

public class NameUtils {

    public static boolean checkName(Audience target, String name) {

        if (ColorUtils.containsColourCharacters(name)) {
            United.messenger().send(target, "general-errors.illegal-characters", ColorUtils.escapeMiniMessage(name));
            return false;
        }

        var maxLength = UnitedLandsConfig.get().general().maxNameLength();
        if (name.length() > maxLength) {
            United.messenger().send(target, "general-errors.text-too-long", String.valueOf(maxLength));
            return false;
        }

        return true;
    }

    public static boolean checkSettlementName(Audience target, String name, Settlement except) {

        if (!checkName(target, name))
            return false;

        var taken = UnitedLandsDataManager.instance().getSettlements().stream()
                .anyMatch(s -> s != except && s.getName().equalsIgnoreCase(name));
        if (taken) {
            United.messenger().send(target, "general-errors.name-taken", name.replace("_", " "));
            return false;
        }

        return true;
    }

    public static boolean checkCountryName(Audience target, String name, Country except, int regionCount) {

        if (!checkName(target, name))
            return false;

        var taken = UnitedLandsDataManager.instance().getCountries().stream()
                .anyMatch(c -> c != except && c.getName().equalsIgnoreCase(name));
        if (taken) {
            United.messenger().send(target, "general-errors.name-taken", name.replace("_", " "));
            return false;
        }

        for (var title : TitleManager.instance().findTitles(name)) {
            var requiredRegions = TitleManager.instance().getRequiredRegions(title);
            if (requiredRegions > 1 && regionCount < requiredRegions) {
                United.messenger().send(target, "player.country.setname.title-not-unlocked",
                        title, String.valueOf(requiredRegions));
                return false;
            }
        }

        return true;
    }

}
