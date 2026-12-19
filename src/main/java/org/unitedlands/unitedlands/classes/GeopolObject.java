package org.unitedlands.unitedlands.classes;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.World;
import org.unitedlands.unitedlands.managers.GeopolAttributeManager;
import org.unitedlands.classes.database.Identifiable;
import org.unitedlands.unitedlands.classes.interfaces.MetadataHolder;
import org.unitedlands.unitedlands.classes.metadata.MetaDataField;
import org.unitedlands.unitedlands.managers.UnitedLandsEconomyManager;
import org.unitedlands.unitedlands.utils.JsonUtils;
import com.google.gson.reflect.TypeToken;
import org.unitedlands.libs.ormlite.field.DataType;
import org.unitedlands.libs.ormlite.field.DatabaseField;

public class GeopolObject implements Identifiable, MetadataHolder {

    public static final String MIN_TAX = "MIN_TAX";
    public static final String MAX_TAX = "MAX_TAX";

    @DatabaseField(id = true, width = 36, canBeNull = false)
    protected UUID uuid;
    @DatabaseField(width = 255)
    protected String name;
    @DatabaseField(canBeNull = true, width = 255, columnName = "tag")
    protected String tag;

    @DatabaseField(width = 255, columnName = "world_name")
    protected String worldName;

    @DatabaseField(width = 36, columnName = "founder_uuid")
    protected UUID founderUuid;
    @DatabaseField(width = 128, columnName = "founder_name")
    protected String founderName;
    @DatabaseField(columnName = "founding_timestamp")
    protected long foundingTimestamp;

    @DatabaseField(columnName = "coastal")
    protected boolean coastal;

    @DatabaseField(columnName = "bankrupt")
    protected boolean bankrupt;

    @DatabaseField(columnName = "bankruptcy_timestamp", canBeNull = true)
    protected Long bankruptcyTimestamp;

    @DatabaseField(canBeNull = true, dataType = DataType.LONG_STRING, columnName = "metadata_serialized", columnDefinition = "MEDIUMTEXT")
    private String metadataSerialized;
    @DatabaseField(canBeNull = true, dataType = DataType.LONG_STRING, columnName = "attributes_serialized", columnDefinition = "MEDIUMTEXT")
    private String attributesSerialized;
    @DatabaseField(canBeNull = true, dataType = DataType.LONG_STRING, columnName = "attribute_modifiers_serialized", columnDefinition = "MEDIUMTEXT")
    private String attributesModifiersSerialized;

    protected transient World world;
    protected transient Map<String, MetaDataField<?>> metadata;
    protected transient Map<String, Double> attributeValues;
    protected transient List<GeopolAttributeModifier> attributeModifiers;

    @Override
    public UUID getUuid() {
        return uuid;
    }

    @Override
    public void setUuid(UUID uuid) {
        this.uuid = uuid;
    }

    public String getName() {
        return name;
    }

    public String getCleanName() {
        return name.replace("_", " ");
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getDisplayName() {
        return getCleanName();
    }

    public String getTag() {
        return tag;
    }

    public boolean hasTag() {
        return tag != null && !tag.isEmpty();
    }

    public void setTag(String tag) {
        this.tag = tag;
    }

    public World getWorld() {
        if (world == null && worldName != null)
            world = Bukkit.getWorld(worldName);
        return world;
    }

    public void setWorld(World world) {
        this.world = world;
        this.worldName = world.getName();
    }

    public String getWorldName() {
        return worldName;
    }

    public void setFounder(OfflinePlayer player) {
        this.founderUuid = player.getUniqueId();
        this.founderName = player.getName();
    }

    public OfflinePlayer getFounder() {
        return Bukkit.getOfflinePlayer(founderUuid);
    }

    public UUID getFounderUuid() {
        return this.founderUuid;
    }

    public String getFounderName() {
        return this.founderName;
    }

    public boolean hasFounder() {
        return founderUuid != null;
    }

    public long getFoundingTimestamp() {
        return foundingTimestamp;
    }

    public void setFoundingTimestamp(long foundingTimestamp) {
        this.foundingTimestamp = foundingTimestamp;
    }

    public boolean isCoastal() {
        return coastal;
    }

    public void setCoastal(boolean coastal) {
        this.coastal = coastal;
    }

    public boolean isBankrupt() {
        return bankrupt;
    }

    public void setBankrupt(boolean bankrupt) {
        this.bankrupt = bankrupt;
    }

    public Long getBankruptcyTimestamp() {
        return bankruptcyTimestamp;
    }

    public void setBankruptcyTimestamp(Long bankruptcyTimestamp) {
        this.bankruptcyTimestamp = bankruptcyTimestamp;
    }

    @Override
    public Map<String, MetaDataField<?>> getMetadata() {
        if (metadata == null) {
            if (metadataSerialized != null && !metadataSerialized.isEmpty()) {
                var t = new TypeToken<Collection<MetaDataField<?>>>() {
                };
                Collection<MetaDataField<?>> parsedData = JsonUtils.deserialize(metadataSerialized, t);
                metadata = new HashMap<>();
                for (var m : parsedData)
                    metadata.put(m.getKey(), m);
            } else {
                metadata = new HashMap<>();
            }
        }
        return metadata;

    }

    @Override
    public boolean hasMetadata(String key) {
        return getMetadata().containsKey(key);
    }

    @Override
    public MetaDataField<?> getMetadata(String key) {
        if (getMetadata() == null)
            return null;
        return getMetadata().get(key);
    }

    @Override
    public void addMetadata(MetaDataField<?> data) {
        if (getMetadata() == null)
            metadata = new HashMap<>();
        metadata.put(data.getKey(), data);
        metadataSerialized = JsonUtils.serialize(metadata.values());
    }

    @Override
    public void removeMetadata(String key) {
        if (getMetadata() == null)
            return;
        metadata.remove(key);
        metadataSerialized = JsonUtils.serialize(metadata.values());
    }

    public GeopolAttributeScope getAttributeScope() {
        return null;
    }

    private Map<String, Double> getAttributeValues() {
        if (attributeValues == null) {
            if (attributesSerialized != null && !attributesSerialized.isEmpty()) {
                try {
                    var t = new TypeToken<HashMap<String, Double>>() {
                    };
                    attributeValues = JsonUtils.deserialize(attributesSerialized, t);
                } catch (Exception ignore) {
                    attributeValues = null;
                }
            }
            if (attributeValues == null)
                attributeValues = new HashMap<>();
        }
        return attributeValues;
    }

    public Set<String> getAttributeKeys() {
        var manager = GeopolAttributeManager.instance();
        if (manager == null)
            return Set.of();
        return manager.getKeys(getAttributeScope());
    }

    public boolean hasAttribute(String key) {
        return getAttributeDefinition(key) != null;
    }

    public GeopolAttributeDefinition getAttributeDefinition(String key) {
        var manager = GeopolAttributeManager.instance();
        if (manager == null)
            return null;
        return manager.getDefinition(getAttributeScope(), key);
    }

    public GeopolAttribute getAttribute(String key) {
        var definition = getAttributeDefinition(key);
        if (definition == null)
            return null;

        var storedValue = getAttributeValues().get(key);
        return new GeopolAttribute(definition, storedValue != null ? storedValue : definition.startValue());
    }

    public void setAttributeValue(String key, double value) {
        getAttributeValues().put(key, value);
        attributesSerialized = JsonUtils.serialize(attributeValues);
    }

    public boolean applyDailyAttributeChanges() {
        boolean changed = false;
        for (var key : getAttributeKeys()) {
            var attribute = getAttribute(key);
            var modifiedAttribute = getModifiedAttribute(key);
            if (attribute == null || modifiedAttribute == null)
                continue;

            var dailyChange = modifiedAttribute.getDailyChange();
            var currentValue = attribute.getCurrentValue();
            var newValue = currentValue;

            if (dailyChange > 0d && currentValue < modifiedAttribute.getDailyChangeCeiling()) {
                newValue = Math.min(currentValue + dailyChange, modifiedAttribute.getDailyChangeCeiling());
            } else if (dailyChange < 0d && currentValue > modifiedAttribute.getDailyChangeFloor()) {
                newValue = Math.max(currentValue + dailyChange, modifiedAttribute.getDailyChangeFloor());
            }

            if (newValue != currentValue) {
                setAttributeValue(key, newValue);
                changed = true;
            }
        }
        return changed;
    }

    public GeopolAttribute getModifiedAttribute(String key) {

        var attribute = getAttribute(key);
        if (attribute == null)
            return null;

        var modifiers = new ArrayList<GeopolAttributeModifier>();
        var savedModifiers = getAttributeModifiers(key);
        if (savedModifiers != null)
            modifiers.addAll(savedModifiers);
        for (var modifier : GeopolAttributeManager.instance().getProvidedModifiers(this)) {
            if (key.equals(modifier.getAttributeKey()))
                modifiers.add(modifier);
        }

        if (modifiers.isEmpty())
            return attribute;

        var finalAttribute = attribute.clone();
        applyModifiers(finalAttribute, modifiers, GeopolAttributeModifier.Mode.ADD);
        applyModifiers(finalAttribute, modifiers, GeopolAttributeModifier.Mode.MULTIPLY);
        return finalAttribute;
    }

    public double getMinTaxPercent() {
        return getTaxLimit(MIN_TAX, 0d);
    }

    public double getMaxTaxPercent() {
        return getTaxLimit(MAX_TAX, 100d);
    }

    private double getTaxLimit(String key, double fallback) {
        var attribute = getModifiedAttribute(key);
        return attribute != null ? Math.clamp(attribute.getCurrentValue(), 0d, 100d) : fallback;
    }

    private static void applyModifiers(GeopolAttribute attribute, List<GeopolAttributeModifier> modifiers,
            GeopolAttributeModifier.Mode mode) {
        for (var modifier : modifiers) {
            if (modifier.getMode() != mode)
                continue;
            attribute.setCurrentValue(apply(attribute.getCurrentValue(), modifier.getValueModifier(), mode));
            attribute.setDailyChangeCeiling(apply(attribute.getDailyChangeCeiling(), modifier.getDailyChangeCeilingModifier(), mode));
            attribute.setDailyChangeFloor(apply(attribute.getDailyChangeFloor(), modifier.getDailyChangeFloorModifier(), mode));
            attribute.setDailyChange(apply(attribute.getDailyChange(), modifier.getDailyChangeModifier(), mode));
        }
    }

    private static double apply(double value, Double modifier, GeopolAttributeModifier.Mode mode) {
        if (modifier == null)
            return value;
        return mode == GeopolAttributeModifier.Mode.ADD ? value + modifier : value * modifier;
    }

    public List<GeopolAttributeModifier> getAttributeModifiers() {
        if (attributeModifiers == null && attributesModifiersSerialized != null
                && !attributesModifiersSerialized.isEmpty()) {
            var t = new TypeToken<List<GeopolAttributeModifier>>() {
            };
            attributeModifiers = JsonUtils.deserialize(attributesModifiersSerialized, t);
        }
        return attributeModifiers;
    }

    public List<GeopolAttributeModifier> getAttributeModifiers(String attributeKey) {
        if (getAttributeModifiers() == null)
            return null;
        return getAttributeModifiers().stream().filter(m -> m.getAttributeKey().equals(attributeKey)).toList();
    }

    public List<GeopolAttributeModifier> getAttributeModifiersByModifierKey(String modifierKey) {
        if (getAttributeModifiers() == null)
            return null;
        return getAttributeModifiers().stream().filter(m -> m.getModifierKey().equals(modifierKey)).toList();
    }

    public void addAttributeModifier(GeopolAttributeModifier modifier) {
        if (getAttributeModifiers() == null)
            attributeModifiers = new ArrayList<>();
        attributeModifiers.add(modifier);
        attributesModifiersSerialized = JsonUtils.serialize(attributeModifiers);
    }

    public void removeAttributeModifiers(String attributeKey) {
        if (getAttributeModifiers() == null)
            return;
        attributeModifiers.removeIf(m -> m.getAttributeKey().equals(attributeKey));
        attributesModifiersSerialized = JsonUtils.serialize(attributeModifiers);
    }

    public void removeAttributeModifiers(String attributeKey, String modifierKey) {
        if (getAttributeModifiers() == null)
            return;
        attributeModifiers
                .removeIf(m -> m.getAttributeKey().equals(attributeKey) && m.getModifierKey().equals(modifierKey));
        attributesModifiersSerialized = JsonUtils.serialize(attributeModifiers);
    }

    public void removeAttributeModifiersByModifierKey(String modifierKey) {
        if (getAttributeModifiers() == null)
            return;
        attributeModifiers.removeIf(m -> m.getModifierKey().equals(modifierKey));
        attributesModifiersSerialized = JsonUtils.serialize(attributeModifiers);
    }

    public double getBalance() {
        return UnitedLandsEconomyManager.instance().getBalance(this.uuid).doubleValue();
    }

    public String getFormattedBalance() {
        return UnitedLandsEconomyManager.instance().format(getBalance());
    }

    public void save() {
    }

    public void saveAndRender() {
    }

    @Override
    public int hashCode() {
        final int prime = 31;
        int result = 1;
        result = prime * result + ((uuid == null) ? 0 : uuid.hashCode());
        return result;
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj)
            return true;
        if (obj == null)
            return false;
        if (getClass() != obj.getClass())
            return false;
        GeopolObject other = (GeopolObject) obj;
        if (uuid == null) {
            if (other.uuid != null)
                return false;
        } else if (!uuid.equals(other.uuid))
            return false;
        return true;
    }

}
