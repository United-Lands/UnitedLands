package org.unitedlands.unitedlands.classes.configs;

import java.util.List;

import org.unitedlands.annotations.UnitedConfig;
import org.unitedlands.annotations.UnitedSection;
import org.unitedlands.annotations.UnitedSetting;
import org.unitedlands.registrars.config.UnitedConfigHandler;
import org.unitedlands.registrars.config.UnitedConfigs;
import org.unitedlands.registrars.config.UnitedDynamicSection;
import org.unitedlands.unitedlands.classes.GeopolAttributeModifier.Mode;

@UnitedConfig(file = "titles.yml")
public interface UnitedLandsTitlesConfig extends UnitedConfigHandler {

    static UnitedLandsTitlesConfig get() {
        return UnitedConfigs.get(UnitedLandsTitlesConfig.class);
    }

    @UnitedSetting(key = "generic-title-tiers", def = "4")
    int genericTitleTiers();

    @UnitedSection(key = "generic-titles")
    UnitedDynamicSection<GenericTitleDefinition> genericTitles();

    @UnitedSetting(key = "requirement-grace-period", def = "604800")
    long requirementGracePeriod();

    @UnitedSection(key = "unique-titles")
    UnitedDynamicSection<UniqueTitleDefinition> uniqueTitles();


    record GenericTitleDefinition(
            @UnitedSetting(key = "required-title-tier", def = "0") int requiredTitleTier,
            @UnitedSetting(key = "titles") List<String> titles) {
    }

    public record UniqueTitleDefinition(
            @UnitedSetting(key = "name", def = "") String name,
            @UnitedSetting(key = "tier", def = "1") int tier,
            @UnitedSetting(key = "emblem", def = "") String emblem,
            @UnitedSetting(key = "gradient") List<String> gradient,
            @UnitedSetting(key = "bold") Boolean bold,
            @UnitedSetting(key = "description", def = "") String description,
            @UnitedSetting(key = "effects-name", def = "") String effectsName,
            @UnitedSetting(key = "primary-regions") List<String> primaryRegions,
            @UnitedSetting(key = "secondary-regions") List<String> secondaryRegions,
            @UnitedSetting(key = "required-secondary-regions", def = "1") int requiredSecondaryRegions,
            @UnitedSection(key = "effects") UniqueTitleEffects effects) {
    }

    record UniqueTitleEffects(
            @UnitedSetting(key = "cosmetic-unlocks") List<String> cosmeticUnlocks,
            @UnitedSection(key = "modifiers") UnitedDynamicSection<UniqueTitleEffectsModifier> modifiers) {
    }

    record UniqueTitleEffectsModifier(
            @UnitedSetting(key = "attribute-key") String attributeKey,
            @UnitedSetting(key = "mode", def = "ADD") Mode mode,
            @UnitedSetting(key = "value-modifier") Double valueModifier,
            @UnitedSetting(key = "daily-change-floor-modifier") Double dailyChangeFloorModifier,
            @UnitedSetting(key = "daily-change-ceiling-modifier") Double dailyChangeCeilingModifier,
            @UnitedSetting(key = "daily-change-modifier") Double dailyChangeModifier) {
    }

}
