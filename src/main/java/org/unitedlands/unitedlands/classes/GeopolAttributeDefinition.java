package org.unitedlands.unitedlands.classes;

import org.bukkit.plugin.java.JavaPlugin;
import org.unitedlands.utils.United;

import net.kyori.adventure.audience.Audience;

public record GeopolAttributeDefinition(
        String key,
        JavaPlugin owner,
        double startValue,
        double dailyChangeFloor,
        double dailyChangeCeiling,
        double dailyChange,
        boolean lowerIsBetter) {

    public static final String MESSAGE_PATH_PREFIX = "geopol-attributes.";

    public String getDisplayName(Audience target) {
        return United.messenger().get(target, MESSAGE_PATH_PREFIX + key, owner);
    }

}
