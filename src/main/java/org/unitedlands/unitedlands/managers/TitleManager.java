package org.unitedlands.unitedlands.managers;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.unitedlands.unitedlands.UnitedLands;
import org.unitedlands.unitedlands.classes.Country;
import org.unitedlands.unitedlands.classes.GeopolAttributeModifier;
import org.unitedlands.unitedlands.classes.GeopolAttributeScope;
import org.unitedlands.unitedlands.classes.GeopolObject;
import org.unitedlands.unitedlands.classes.Region;
import org.unitedlands.unitedlands.classes.configs.UnitedLandsTitlesConfig;
import org.unitedlands.utils.United;

import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;

public class TitleManager {

    private static TitleManager instance;

    public static TitleManager instance() {
        return instance;
    }

    public static final String TITLE_MODIFIER_KEY_PREFIX = "unique-title-";

    private List<GenericTitleEntry> entries = new ArrayList<>();
    private Map<String, Integer> tierByTitle = new HashMap<>();
    private Map<String, List<GeopolAttributeModifier>> modifiersByTitle = new HashMap<>();

    public TitleManager() {
        instance = this;
        loadSettings();
        GeopolAttributeManager.instance().registerModifierProvider(UnitedLands.instance(), this::getTitleModifiers);
    }

    public void loadSettings() {

        loadTitleModifiers();

        entries = new ArrayList<>();
        tierByTitle = new HashMap<>();

        var tiers = UnitedLandsTitlesConfig.get().genericTitleTiers();

        for (int tier = 1; tier <= tiers; tier++) {
            var definition = UnitedLandsTitlesConfig.get().genericTitles().get("tier-" + tier);
            if (definition == null || definition.titles() == null)
                continue;
            for (String title : definition.titles()) {
                // Match whole words only: no letter or digit directly before or after
                Pattern pattern = Pattern.compile(
                        "(?<![\\p{L}\\p{N}])" + Pattern.quote(normalize(title)) + "(?![\\p{L}\\p{N}])");
                entries.add(new GenericTitleEntry(title, tier, pattern));
                tierByTitle.put(title, tier);
            }
        }

        entries.sort(Comparator.comparingInt((GenericTitleEntry e) -> e.title().length()).reversed());
    }

    public List<String> findTitles(String countryName) {
        if (countryName == null || countryName.isBlank())
            return List.of();

        String text = normalize(countryName);
        boolean[] claimed = new boolean[text.length()];
        TreeMap<Integer, String> found = new TreeMap<>();

        for (GenericTitleEntry entry : entries) {
            Matcher m = entry.pattern().matcher(text);
            while (m.find()) {
                if (isClaimed(claimed, m.start(), m.end()))
                    continue;
                Arrays.fill(claimed, m.start(), m.end(), true);
                found.put(m.start(), entry.title());
            }
        }
        return new ArrayList<>(new LinkedHashSet<>(found.values()));
    }

    public int tierOf(String title) {
        return tierByTitle.getOrDefault(title, -1);
    }

    private static boolean isClaimed(boolean[] claimed, int start, int end) {
        for (int i = start; i < end; i++) {
            if (claimed[i])
                return true;
        }
        return false;
    }

    public int getRequiredTitleTier(String title) {
        var tier = tierOf(title);
        if (tier != -1) {
            return UnitedLandsTitlesConfig.get().genericTitles().get("tier-" + tier).requiredTitleTier();
        } else {
            return 0;
        }
    }

    public Country getUniqueTitleHolder(String title) {
        return UnitedLandsDataManager.instance().getCountries().stream().filter(c -> c.hasClaimedTitle(title))
                .findFirst().orElse(null);
    }

    public Map<String, Country> getUniqueTitleHolders() {
        var holders = new HashMap<String, Country>();
        for (var country : UnitedLandsDataManager.instance().getCountries())
            for (var title : country.getClaimedTitles())
                holders.putIfAbsent(title, country);
        return holders;
    }

    public boolean isUniqueTitleClaimed(String title) {
        return getUniqueTitleHolder(title) != null;
    }

    public static final String MAX_TITLE_CLAIMS_PER_TIER = "MAX_TITLE_CLAIMS_PER_TIER";
    public static final String TITLE_EQUIP_COOLDOWN = "TITLE_EQUIP_COOLDOWN";

    public int getTitleTier(String title) {
        if (title == null)
            return -1;
        var definition = UnitedLandsTitlesConfig.get().uniqueTitles().get(title);
        return definition != null ? definition.tier() : -1;
    }

    public String equipTitle(Country country, String title) {
        var tier = getTitleTier(title);
        var replaced = getActiveTitles(country).stream().filter(t -> getTitleTier(t) == tier).findFirst()
                .orElse(null);

        var equipped = new HashSet<>(country.getEquippedTitles());
        equipped.removeIf(t -> getTitleTier(t) == tier);
        equipped.add(title);
        country.setEquippedTitles(equipped);
        country.setLastTitleEquip(System.currentTimeMillis());
        country.saveAndRender();
        return replaced;
    }

    public void unequipTitle(Country country, String title) {
        if (!country.hasEquippedTitle(title))
            return;

        country.removeEquippedTitle(title);
        country.saveAndRender();
    }

    public List<String> getActiveTitles(Country country) {
        var uniqueTitles = UnitedLandsTitlesConfig.get().uniqueTitles();
        var byTier = new TreeMap<Integer, String>(Comparator.reverseOrder());
        country.getEquippedTitles().stream()
                .filter(t -> uniqueTitles.get(t) != null && country.hasClaimedTitle(t))
                .sorted()
                .forEach(t -> byTier.putIfAbsent(uniqueTitles.get(t).tier(), t));
        return List.copyOf(byTier.values());
    }

    public List<String> sortByTier(Collection<String> titles) {
        return titles.stream()
                .sorted(Comparator.comparingInt(this::getTitleTier).reversed()
                        .thenComparing(t -> getTitleName(t), String.CASE_INSENSITIVE_ORDER))
                .toList();
    }

    public String getDisplayTitle(Country country) {
        var active = getActiveTitles(country);
        return active.isEmpty() ? null : active.get(0);
    }

    public boolean normalizeEquippedTitles(Country country) {
        var active = new HashSet<>(getActiveTitles(country));
        if (active.equals(country.getEquippedTitles()))
            return false;
        country.setEquippedTitles(active);
        return true;
    }

    public long getRemainingEquipCooldown(Country country) {
        var attribute = country.getModifiedAttribute(TITLE_EQUIP_COOLDOWN);
        if (attribute == null || country.getLastTitleEquip() <= 0L)
            return 0L;
        var cooldown = (long) (attribute.getCurrentValue() * 1000d);
        return Math.max(0L, country.getLastTitleEquip() + cooldown - System.currentTimeMillis());
    }

    public Integer getMaxTitleClaimsPerTier(Country country) {
        var attribute = country.getModifiedAttribute(MAX_TITLE_CLAIMS_PER_TIER);
        return attribute != null ? (int) attribute.getCurrentValue() : null;
    }

    public boolean hasReachedTierClaimLimit(Country country, String title) {
        var max = getMaxTitleClaimsPerTier(country);
        if (max == null)
            return false;
        return country.countClaimedTitlesOfTier(getTitleTier(title)) >= max;
    }

    public void checkTitleRequirements(Country country, boolean newDay) {

        var claimedTitles = List.copyOf(country.getClaimedTitles());
        var normalized = normalizeEquippedTitles(country);
        if (claimedTitles.isEmpty() && country.getTitleGraceStarts().isEmpty()) {
            if (normalized)
                country.saveAndRender();
            return;
        }

        var gracePeriod = UnitedLandsTitlesConfig.get().requirementGracePeriod() * 1000L;
        var now = System.currentTimeMillis();
        var changed = false;
        var rerender = normalized;

        for (var staleTitle : List.copyOf(country.getTitleGraceStarts().keySet())) {
            if (!claimedTitles.contains(staleTitle)) {
                country.setTitleGraceStart(staleTitle, null);
                changed = true;
            }
        }

        for (var title : claimedTitles) {
            if (UnitedLandsTitlesConfig.get().uniqueTitles().get(title) == null)
                continue;

            var titleName = getTitleName(title);
            var graceStart = country.getTitleGraceStart(title);

            if (validateUniqueTitle(country, title).claimable()) {
                if (graceStart != null) {
                    country.setTitleGraceStart(title, null);
                    changed = true;
                    United.messenger().send(country.getOnlinePlayers(),
                            "player.country.titles.requirements-restored", titleName);
                }
                continue;
            }

            if (graceStart == null) {
                country.setTitleGraceStart(title, now);
                changed = true;
                United.messenger().send(country.getOnlinePlayers(), "player.country.titles.requirements-lost",
                        titleName, title, United.formatter().formatDuration(gracePeriod));
                continue;
            }

            if (!newDay)
                continue;

            var remaining = graceStart + gracePeriod - now;
            if (remaining <= 0) {
                revokeTitle(country, title);
                changed = true;
                rerender = true;
            } else {
                United.messenger().send(country.getOnlinePlayers(), "player.country.titles.requirements-reminder",
                        titleName, title, United.formatter().formatDuration(remaining));
            }
        }

        if (rerender)
            country.saveAndRender();
        else if (changed)
            country.save();
    }

    public Long getRemainingGraceTime(Country country, String title) {
        var graceStart = country.getTitleGraceStart(title);
        if (graceStart == null)
            return null;
        var gracePeriod = UnitedLandsTitlesConfig.get().requirementGracePeriod() * 1000L;
        return Math.max(0L, graceStart + gracePeriod - System.currentTimeMillis());
    }

    public void grantTitle(Country country, String title) {
        country.addClaimedTitle(title);
        country.setTitleGraceStart(title, null);
        country.save();
    }

    public void removeTitle(Country country, String title) {
        clearTitle(country, title);
        country.saveAndRender();
    }

    private void clearTitle(Country country, String title) {
        country.removeEquippedTitle(title);
        country.removeClaimedTitle(title);
        country.setTitleGraceStart(title, null);
    }

    private void revokeTitle(Country country, String title) {
        clearTitle(country, title);

        United.logger().info("Country " + country.getName() + " lost unique title " + title
                + " after its requirement grace period ran out.", "UnitedLands");
        United.messenger().broadcast("player.country.titles.revoked-broadcast", country.getCleanName(),
                getTitleName(title));
    }

    public List<String> validateTitleConfig() {

        var issues = new ArrayList<String>();
        var regionNames = new HashSet<String>();
        for (var region : UnitedLandsDataManager.instance().getRegions())
            regionNames.add(region.getDefaultName());

        var uniqueTitles = UnitedLandsTitlesConfig.get().uniqueTitles();
        var highestUniqueTier = 0;
        for (var title : uniqueTitles.keys()) {
            var definition = uniqueTitles.get(title);

            if (definition.tier() < 1)
                issues.add(title + ": tier must be 1 or higher (is " + definition.tier() + ").");
            highestUniqueTier = Math.max(highestUniqueTier, definition.tier());

            var primaryRegions = definition.primaryRegions() != null ? definition.primaryRegions() : List.<String>of();
            var secondaryRegions = definition.secondaryRegions() != null ? definition.secondaryRegions()
                    : List.<String>of();

            for (var region : primaryRegions) {
                if (!regionNames.contains(region))
                    issues.add(title + ": primary region '" + region + "' does not exist.");
                if (secondaryRegions.contains(region))
                    issues.add(title + ": region '" + region + "' is listed as both primary and secondary.");
            }
            for (var region : secondaryRegions) {
                if (!regionNames.contains(region))
                    issues.add(title + ": secondary region '" + region + "' does not exist.");
            }

            var requiredSecondary = definition.requiredSecondaryRegions();
            if (requiredSecondary < 0)
                issues.add(title + ": required-secondary-regions is negative (" + requiredSecondary + ").");
            else if (!secondaryRegions.isEmpty() && requiredSecondary > secondaryRegions.size())
                issues.add(title + ": required-secondary-regions (" + requiredSecondary + ") is higher than the "
                        + secondaryRegions.size() + " secondary region(s) listed, so the title can never be claimed.");

            var gradient = definition.gradient() != null ? definition.gradient() : List.<String>of();
            for (var color : gradient) {
                if (!isValidColor(color))
                    issues.add(title + ": gradient color '" + color + "' is not a valid hex or named color.");
            }

            var effects = definition.effects();
            if (effects == null || effects.modifiers() == null)
                continue;
            for (var modifierKey : effects.modifiers().keys()) {
                var modifier = effects.modifiers().get(modifierKey);
                var attributeKey = modifier.attributeKey();
                if (attributeKey == null || attributeKey.isBlank())
                    issues.add(title + ": modifier '" + modifierKey + "' has no attribute-key.");
                else if (GeopolAttributeManager.instance().getDefinition(GeopolAttributeScope.COUNTRY,
                        attributeKey) == null)
                    issues.add(title + ": modifier '" + modifierKey + "' uses unknown country attribute '"
                            + attributeKey + "'.");
                if (modifier.mode() == null)
                    issues.add(title + ": modifier '" + modifierKey + "' has no valid mode (ADD or MULTIPLY).");
            }
        }

        var genericTitles = UnitedLandsTitlesConfig.get().genericTitles();
        for (int tier = 1; tier <= UnitedLandsTitlesConfig.get().genericTitleTiers(); tier++) {
            var definition = genericTitles.get("tier-" + tier);
            if (definition == null) {
                issues.add("generic-titles: section 'tier-" + tier + "' is missing, its titles are not loaded.");
                continue;
            }
            if (definition.requiredTitleTier() > highestUniqueTier)
                issues.add("generic-titles: tier-" + tier + " requires a unique title of tier "
                        + definition.requiredTitleTier() + ", but the highest unique title tier is " + highestUniqueTier
                        + ", so its titles can never be unlocked.");
        }

        for (var issue : issues)
            United.logger().warning("Title config: " + issue, "UnitedLands");
        if (issues.isEmpty())
            United.logger().info("Title config: " + uniqueTitles.keys().size() + " unique titles validated.",
                    "UnitedLands");

        return issues;
    }

    private static boolean isValidColor(String color) {
        if (color == null || color.isBlank())
            return false;
        if (color.startsWith("#"))
            return TextColor.fromHexString(color) != null;
        return NamedTextColor.NAMES.value(color.toLowerCase(Locale.ROOT)) != null;
    }

    public String resolveUniqueTitle(String input) {
        if (input == null)
            return null;
        var titles = UnitedLandsTitlesConfig.get().uniqueTitles();
        if (titles.get(input) != null)
            return input;
        var normalized = normalize(input);
        for (var key : titles.keys())
            if (normalize(key).equals(normalized) || normalize(getTitleName(key)).equals(normalized))
                return key;
        return null;
    }

    public String getTitleArgument(String title) {
        return getTitleName(title).trim().replaceAll("\s+", "_");
    }

    public List<String> getTitleArguments(Collection<String> titles) {
        return titles.stream().map(this::getTitleArgument).sorted(String.CASE_INSENSITIVE_ORDER).toList();
    }

    public String getTitleName(String title) {
        if (title == null)
            return null;
        var titleDefinition = UnitedLandsTitlesConfig.get().uniqueTitles().get(title);
        if (titleDefinition != null && titleDefinition.name() != null && !titleDefinition.name().isBlank())
            return titleDefinition.name();
        return title.replace("_", " ");
    }

    public String styleCountryName(String title, String countryName) {
        if (title == null || countryName == null)
            return null;
        var titleDefinition = UnitedLandsTitlesConfig.get().uniqueTitles().get(title);
        if (titleDefinition == null)
            return null;

        var styled = countryName;

        var emblem = titleDefinition.emblem();
        if (emblem != null && !emblem.isBlank())
            styled = emblem + " " + styled + " " + emblem;

        var gradient = titleDefinition.gradient();
        if (gradient != null && gradient.size() == 1)
            styled = "<color:" + gradient.get(0) + ">" + styled + "</color>";
        else if (gradient != null && gradient.size() > 1)
            styled = "<gradient:" + String.join(":", gradient) + ">" + styled + "</gradient>";

        if (Boolean.TRUE.equals(titleDefinition.bold()))
            styled = "<b>" + styled + "</b>";

        return styled;
    }

    public List<GeopolAttributeModifier> getTitleModifiers(String title) {
        if (title == null)
            return List.of();
        return modifiersByTitle.getOrDefault(title, List.of());
    }

    private List<GeopolAttributeModifier> getTitleModifiers(GeopolObject target) {
        if (!(target instanceof Country country))
            return List.of();
        var modifiers = new ArrayList<GeopolAttributeModifier>();
        for (var title : getActiveTitles(country))
            modifiers.addAll(getTitleModifiers(title));
        return modifiers;
    }

    private void loadTitleModifiers() {
        modifiersByTitle = new HashMap<>();

        var uniqueTitles = UnitedLandsTitlesConfig.get().uniqueTitles();
        for (var title : uniqueTitles.keys()) {
            var effects = uniqueTitles.get(title).effects();
            if (effects == null || effects.modifiers() == null)
                continue;

            var modifiers = new ArrayList<GeopolAttributeModifier>();
            for (var titleModifier : effects.modifiers().values()) {
                modifiers.add(new GeopolAttributeModifier(
                        titleModifier.attributeKey(),
                        TITLE_MODIFIER_KEY_PREFIX + title,
                        titleModifier.mode(),
                        titleModifier.valueModifier(),
                        titleModifier.dailyChangeFloorModifier(),
                        titleModifier.dailyChangeCeilingModifier(),
                        titleModifier.dailyChangeModifier()));
            }
            modifiersByTitle.put(title, List.copyOf(modifiers));
        }
    }

    public UniqueTitleValidation validateUniqueTitle(Country country, String titleName) {

        var titleConfig = UnitedLandsTitlesConfig.get().uniqueTitles().get(titleName);

        var ownedRegions = country.getRegions().stream().map(Region::getDefaultName).toList();
        var requiredPrimaryRegions = titleConfig.primaryRegions() != null ? titleConfig.primaryRegions()
                : List.<String>of();
        var requiredSecondaryRegions = titleConfig.secondaryRegions() != null ? titleConfig.secondaryRegions()
                : List.<String>of();
        var requiredSecondaryCount = Math.max(0, titleConfig.requiredSecondaryRegions());

        var ownedPrimaryRegions = requiredPrimaryRegions.stream().filter(r -> ownedRegions.contains(r)).toList();
        var missingPrimaryRegions = requiredPrimaryRegions.stream().filter(r -> !ownedRegions.contains(r)).toList();

        List<String> ownedSecondaryRegions;
        List<String> missingSecondaryRegions;
        if (requiredSecondaryRegions.isEmpty()) {
            ownedSecondaryRegions = requiredSecondaryCount > 0
                    ? ownedRegions.stream().filter(r -> !requiredPrimaryRegions.contains(r)).toList()
                    : List.of();
            missingSecondaryRegions = List.of();
        } else {
            ownedSecondaryRegions = requiredSecondaryRegions.stream().filter(r -> ownedRegions.contains(r)).toList();
            missingSecondaryRegions = requiredSecondaryRegions.stream().filter(r -> !ownedRegions.contains(r))
                    .toList();
        }

        boolean claimable = missingPrimaryRegions.isEmpty()
                && ownedSecondaryRegions.size() >= requiredSecondaryCount;

        return new UniqueTitleValidation(
                ownedPrimaryRegions,
                missingPrimaryRegions,
                requiredPrimaryRegions.size(),
                ownedSecondaryRegions,
                missingSecondaryRegions,
                requiredSecondaryCount,
                claimable);

    }

    // Helpers

    private record GenericTitleEntry(
            String title,
            int tier,
            Pattern pattern) {
    }

    public record UniqueTitleValidation(
            List<String> ownedPrimaryRegions,
            List<String> missingPrimaryRegions,
            int requiredPrimaryRegionCount,
            List<String> ownedSecondaryRegions,
            List<String> missingSecondaryRegions,
            int requiredSecondaryRegionCount,
            boolean claimable) {
    }

    private static String normalize(String s) {
        String n = Normalizer.normalize(s, Normalizer.Form.NFD).replaceAll("\\p{M}+", "");
        n = n.replaceAll("[ʻ'’`]", "");
        n = n.toLowerCase(Locale.ROOT);
        return n.replaceAll("[\\s_]+", "_");
    }

}
