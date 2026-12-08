package org.unitedlands.unitedlands.managers;

import java.util.Collection;
import java.util.Collections;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.bukkit.plugin.java.JavaPlugin;
import org.unitedlands.registrars.config.UnitedDynamicSection;
import org.unitedlands.unitedlands.UnitedLands;
import org.unitedlands.unitedlands.classes.GeopolAttributeDefinition;
import org.unitedlands.unitedlands.classes.GeopolAttributeScope;
import org.unitedlands.unitedlands.classes.configs.UnitedLandsConfig;
import org.unitedlands.unitedlands.classes.configs.UnitedLandsConfig.GeopolAttributeDefaults;
import org.unitedlands.utils.United;

public class GeopolAttributeManager {

    private static GeopolAttributeManager instance;

    public static GeopolAttributeManager instance() {
        return instance;
    }

    private final Map<GeopolAttributeScope, Map<String, GeopolAttributeDefinition>> definitions = new EnumMap<>(
            GeopolAttributeScope.class);

    public GeopolAttributeManager() {
        instance = this;
        for (var scope : GeopolAttributeScope.values())
            definitions.put(scope, new LinkedHashMap<>());
        loadSettings();
    }

    public void loadSettings() {
        var plugin = UnitedLands.instance();
        var defaults = UnitedLandsConfig.get().geopolAttributeDefaults();
        unregisterAll(plugin);
        register(plugin, GeopolAttributeScope.SETTLEMENT, defaults.settlement());
        register(plugin, GeopolAttributeScope.COUNTRY, defaults.country());
    }

    public void register(JavaPlugin owner, GeopolAttributeScope scope,
            UnitedDynamicSection<GeopolAttributeDefaults> section) {
        if (section == null)
            return;
        for (var key : section.keys())
            register(owner, scope, key, section.get(key));
    }

    public void register(JavaPlugin owner, GeopolAttributeScope scope, String key, GeopolAttributeDefaults defaults) {
        if (owner == null || scope == null || key == null || defaults == null)
            return;

        var definition = new GeopolAttributeDefinition(key, owner, defaults.startValue(), defaults.dailyChangeFloor(),
                defaults.dailyChangeCeiling(), defaults.dailyChange());

        var previous = definitions.get(scope).put(key, definition);
        if (previous != null && previous.owner() != owner)
            United.logger().warning("Geopol attribute " + key + " (" + scope + ") of " + previous.owner().getName()
                    + " was replaced by a definition of " + owner.getName() + ".");
    }

    public void unregisterAll(JavaPlugin owner) {
        for (var scopeDefinitions : definitions.values())
            scopeDefinitions.values().removeIf(d -> d.owner() == owner);
    }

    public GeopolAttributeDefinition getDefinition(GeopolAttributeScope scope, String key) {
        if (scope == null || key == null)
            return null;
        return definitions.get(scope).get(key);
    }

    public Collection<GeopolAttributeDefinition> getDefinitions(GeopolAttributeScope scope) {
        if (scope == null)
            return List.of();
        return List.copyOf(definitions.get(scope).values());
    }

    public Set<String> getKeys(GeopolAttributeScope scope) {
        if (scope == null)
            return Set.of();
        return Collections.unmodifiableSet(new LinkedHashSet<>(definitions.get(scope).keySet()));
    }

}
