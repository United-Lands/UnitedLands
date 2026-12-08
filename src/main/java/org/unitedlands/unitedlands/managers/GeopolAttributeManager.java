package org.unitedlands.unitedlands.managers;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArrayList;

import org.bukkit.plugin.java.JavaPlugin;
import org.unitedlands.registrars.config.UnitedDynamicSection;
import org.unitedlands.unitedlands.UnitedLands;
import org.unitedlands.unitedlands.classes.GeopolAttributeDefinition;
import org.unitedlands.unitedlands.classes.GeopolAttributeModifier;
import org.unitedlands.unitedlands.classes.GeopolObject;
import org.unitedlands.unitedlands.classes.interfaces.GeopolModifierProvider;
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

    private final List<RegisteredModifierProvider> modifierProviders = new CopyOnWriteArrayList<>();

    private record RegisteredModifierProvider(JavaPlugin owner, GeopolModifierProvider provider) {
    }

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
                defaults.dailyChangeCeiling(), defaults.dailyChange(),
                Boolean.TRUE.equals(defaults.lowerIsBetter()));

        var previous = definitions.get(scope).put(key, definition);
        if (previous != null && previous.owner() != owner)
            United.logger().warning("Geopol attribute " + key + " (" + scope + ") of " + previous.owner().getName()
                    + " was replaced by a definition of " + owner.getName() + ".");
    }

    public void unregisterAll(JavaPlugin owner) {
        for (var scopeDefinitions : definitions.values())
            scopeDefinitions.values().removeIf(d -> d.owner() == owner);
    }

    public void registerModifierProvider(JavaPlugin owner, GeopolModifierProvider provider) {
        if (owner == null || provider == null)
            return;
        modifierProviders.add(new RegisteredModifierProvider(owner, provider));
    }

    public void unregisterModifierProviders(JavaPlugin owner) {
        modifierProviders.removeIf(p -> p.owner() == owner);
    }

    public List<GeopolAttributeModifier> getProvidedModifiers(GeopolObject target) {
        if (target == null || modifierProviders.isEmpty())
            return List.of();

        var result = new ArrayList<GeopolAttributeModifier>();
        for (var registered : modifierProviders) {
            try {
                var modifiers = registered.provider().getModifiers(target);
                if (modifiers != null)
                    result.addAll(modifiers);
            } catch (Exception ex) {
                United.logger().warning("Geopol modifier provider of " + registered.owner().getName()
                        + " failed for " + target.getName() + ": " + ex.getMessage());
            }
        }
        return result;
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
