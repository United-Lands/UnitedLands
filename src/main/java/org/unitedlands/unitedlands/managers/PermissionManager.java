package org.unitedlands.unitedlands.managers;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Tag;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Player;
import org.unitedlands.unitedlands.UnitedLands;
import org.unitedlands.unitedlands.classes.Citizen;
import org.unitedlands.unitedlands.classes.LocationMembership;
import org.unitedlands.unitedlands.classes.PermissionHolder;
import org.unitedlands.unitedlands.classes.PermissionType;
import org.unitedlands.unitedlands.classes.PlotType;
import org.unitedlands.unitedlands.classes.PlotTypeBehavior;
import org.unitedlands.unitedlands.classes.Settlement;
import org.unitedlands.unitedlands.classes.Country;
import org.unitedlands.unitedlands.classes.Region;
import org.unitedlands.unitedlands.classes.SettlementChunk;
import org.unitedlands.unitedlands.classes.configs.UnitedLandsConfig;
import org.unitedlands.unitedlands.classes.events.base.PermissablePlayerActionEvent;
import org.unitedlands.unitedlands.utils.CoordinateUtils;
import org.unitedlands.utils.United;

public class PermissionManager {

    private static PermissionManager instance;

    public static PermissionManager instance() {
        return instance;
    }

    public PermissionManager() {
        instance = this;
        loadSettings();
    }

    private List<String> settlementRanks = new ArrayList<>();
    private List<String> countryRanks = new ArrayList<>();

    private List<Tag<Material>> protectedContainerTags = new ArrayList<>();
    private List<Tag<Material>> protectedUseBlockTags = new ArrayList<>();
    private List<Tag<Material>> protectedSwitchTags = new ArrayList<>();

    private Map<String, Set<String>> settlementRankPermissions = new HashMap<>();
    private Map<String, Set<String>> countryRankPermissions = new HashMap<>();

    private Map<String, PlotType> plotTypes = new HashMap<>();

    // *************************************************************
    // Global admin overrides
    // *************************************************************

    public boolean hasGlobalOverrides(Player player) {
        if (player.hasPermission("united.lands.admin"))
            return true;
        return false;
    }

    // *************************************************************
    // Permissions related to settlement, region and country ranks
    // *************************************************************

    public void loadSettings() {

        var newSettlementRankPermissions = new HashMap<String, Set<String>>();
        var newCountryRankPermissions = new HashMap<String, Set<String>>();
        var newSettlementRanks = new ArrayList<String>();
        var newCountryRanks = new ArrayList<String>();
        var config = UnitedLands.instance().getPermissionConfig().get();

        var settlementRankSection = config.getConfigurationSection("settlement");
        for (var key : settlementRankSection.getKeys(false)) {
            newSettlementRanks.add(key);
            for (String perm : settlementRankSection.getStringList(key))
                newSettlementRankPermissions.computeIfAbsent(perm, k -> new HashSet<>()).add(key);
        }

        var countryRankSection = config.getConfigurationSection("country");
        for (var key : countryRankSection.getKeys(false)) {
            newCountryRanks.add(key);
            for (String perm : countryRankSection.getStringList(key))
                newCountryRankPermissions.computeIfAbsent(perm, k -> new HashSet<>()).add(key);
        }

        settlementRankPermissions = newSettlementRankPermissions;
        countryRankPermissions = newCountryRankPermissions;
        settlementRanks = newSettlementRanks;
        countryRanks = newCountryRanks;

        var protection = UnitedLandsConfig.get().protection();
        protectedContainerTags = loadBlockTags(protection.containerTags());
        protectedUseBlockTags = loadBlockTags(protection.useBlockTags());
        protectedSwitchTags = loadBlockTags(protection.switchTags());

        var newPlotTypes = new HashMap<String, PlotType>();
        UnitedLandsConfig.get().settlementChunks().toMap()
                .forEach((name, settings) -> newPlotTypes.put(name, PlotType.fromSettings(name, settings)));
        plotTypes = newPlotTypes;

        United.logger().info("Permissions config loaded.", "UnitedLands");
    }

    private List<Tag<Material>> loadBlockTags(List<String> tagNames) {
        var tags = new ArrayList<Tag<Material>>();
        if (tagNames == null)
            return tags;
        for (var strTag : tagNames) {
            NamespacedKey key = NamespacedKey.minecraft(strTag);
            Tag<Material> tag = Bukkit.getTag(Tag.REGISTRY_BLOCKS, key, Material.class);
            if (tag != null) {
                tags.add(tag);
            } else {
                United.logger().warning("Unknown block tag: " + strTag, "UnitedLands");
            }
        }
        return tags;
    }

    public boolean hasAnyPermission(Player player, List<String> perms) {
        for (var perm : perms) {
            if (player.hasPermission(perm))
                return true;
        }

        return false;
    }

    public boolean hasRankPermission(String permission, Player player) {
        var citizen = UnitedLandsDataManager.instance().getCitizen(player);
        if (citizen == null)
            return false;
        return hasRankPermission(permission, citizen);
    }

    public boolean hasRankPermission(String permission, Citizen citizen) {
        return holdsAnyRank(citizen.getSettlementRanks(), settlementRankPermissions.get(permission))
                || holdsAnyRank(citizen.getCountryRanks(), countryRankPermissions.get(permission));
    }

    private boolean holdsAnyRank(Collection<String> citizenRanks, Set<String> requiredRanks) {
        if (citizenRanks == null || requiredRanks == null)
            return false;
        for (var rank : citizenRanks) {
            if (requiredRanks.contains(rank))
                return true;
        }
        return false;
    }

    public List<String> getSettlementRanks() {
        return settlementRanks;
    }

    public List<String> getCountryRanks() {
        return countryRanks;
    }

    // *************************************************************
    // Permissions related to a specific location (settlement chunk or region)
    // *************************************************************

    public boolean checkLocationPermissions(Player player, Location eventLocation, PermissionType type) {
        return checkLocationPermissions(player, eventLocation, type, false, null, null);
    }

    public boolean checkLocationPermissions(Player player, Location eventLocation, PermissionType type,
            Material material) {
        return checkLocationPermissions(player, eventLocation, type, true, material, null);
    }

    public boolean checkLocationPermissions(Player player, Location eventLocation, PermissionType type,
            EntityType entityType) {
        return checkLocationPermissions(player, eventLocation, type, true, null, entityType);
    }

    private boolean checkLocationPermissions(Player player, Location eventLocation, PermissionType type,
            boolean applyRestrictions, Material material, EntityType entityType) {

        var chunkCoordinates = CoordinateUtils.locationToChunkCoordinates(eventLocation);
        var settlementChunk = UnitedLandsDataManager.instance().getSettlementChunk(chunkCoordinates);
        if (settlementChunk != null) {
            var playerCache = PlayerCacheManager.instance().getPlayerCache(player);
            int membership;
            if (settlementChunk.equals(playerCache.getCachedSettlementChunk())) {
                membership = playerCache.getChunkMembership();
            } else {
                membership = calculateChunkMembership(settlementChunk, player);
            }

            boolean hasSettlementChunkPermission = hasLocationPermissions(settlementChunk, membership, type);
            if (hasSettlementChunkPermission && applyRestrictions)
                hasSettlementChunkPermission = passesPlotTypeRestrictions(settlementChunk, membership, type, material,
                        entityType);

            PermissablePlayerActionEvent event = new PermissablePlayerActionEvent(player, eventLocation, type,
                    material, entityType);
            event.setCancelled(!hasSettlementChunkPermission);
            event.callEvent();

            return !event.isCancelled();
        } else {
            // var regionCoords =
            // CoordinateUtils.locationToRegionCoordinates(eventLocation);
            var region = UnitedLandsDataManager.instance()
                    .getRegion(CoordinateUtils.locationToChunkCenterCoordinates(eventLocation));

            if (region != null) {
                var playerCache = PlayerCacheManager.instance().getPlayerCache(player);
                int membership;
                if (region.equals(playerCache.getCachedRegion())) {
                    membership = playerCache.getRegionMembership();
                } else {
                    membership = calculateRegionMembership(region, player);
                }

                PermissablePlayerActionEvent event = new PermissablePlayerActionEvent(player, eventLocation, type,
                        material, entityType);
                event.setCancelled(!hasLocationPermissions(region, membership, type));
                event.callEvent();

                return !event.isCancelled();
            }
        }
        return UnitedLandsConfig.get().general().protectUnclaimedLand();
    }

    private boolean passesPlotTypeRestrictions(SettlementChunk settlementChunk, int membership, PermissionType type,
            Material material, EntityType entityType) {
        var plotType = settlementChunk.getPlotType();
        if (plotType == null)
            return true;
        if (entityType != null)
            return plotType.allowsEntity(type, entityType, membership);
        return plotType.allowsMaterial(type, material, membership);
    }

    public boolean hasLocationPermissions(PermissionHolder holder, int membership, PermissionType type) {
        return (getLocationPermissions(holder, type) & membership) != 0;
    }

    public int getLocationPermissions(PermissionHolder holder, PermissionType type) {
        switch (type) {
            case BREAK:
                return holder.getBreakPermissions();
            case PLACE:
                return holder.getPlacePermissions();
            case CONTAINER:
                return holder.getContainerPermissions();
            case SWITCH:
                return holder.getSwitchPermissions();
            case BLOCK_USE:
                return holder.getBlockUsePermissions();
            case INTERACT:
                return holder.getInteractPermissions();
            default:
                return 0;
        }
    }

    public int calculateChunkMembership(SettlementChunk settlementChunk, Player player) {

        var citizen = UnitedLandsDataManager.instance().getCitizen(player);
        if (citizen == null) {
            United.logger().error("CRITICAL: Could not retrieve citizen data of player " + player.getName());
            return 0;
        }

        var settlement = settlementChunk.getSettlement();
        int membership = calculateSettlementRelation(settlement, citizen);

        if (settlementChunk.hasOwner() && settlementChunk.getOwner().equals(citizen)) {
            membership |= LocationMembership.OWNER;
        }

        // Settlement mayor
        if (citizen.isMayor() && settlement.equals(citizen.getSettlement())) {
            membership |= LocationMembership.OWNER;
        }

        if (settlementChunk.getTrustList().contains(citizen)) {
            membership |= LocationMembership.TRUSTED;
        }

        // Settlement Trusted
        if (settlement.getTrustList().contains(citizen)) {
            membership |= LocationMembership.TRUSTED;
        }

        return membership;
    }

    public int calculateSettlementRelation(Settlement settlement, Citizen citizen) {

        // Settlement Resident
        if (settlement.getCitizens().contains(citizen)) {
            return LocationMembership.SETTLEMENT_RESIDENT;
        }

        // Region Resident
        if (settlement.hasRegion() && citizen.hasSettlement() && citizen.getSettlement().hasRegion()) {
            if (settlement.getRegion().equals(citizen.getSettlement().getRegion())) {
                return LocationMembership.REGION_RESIDENT;
            }
        }

        if (settlement.hasCountry() && citizen.hasSettlement() && citizen.getSettlement().hasCountry()) {
            if (settlement.getCountry().equals(citizen.getSettlement().getCountry())) {
                return LocationMembership.COUNTRY_RESIDENT;
            }
        }

        return LocationMembership.FOREIGNER;
    }

    public int calculateRegionMembership(Region region, Player player) {

        var citizen = UnitedLandsDataManager.instance().getCitizen(player);
        if (citizen == null) {
            United.logger().error("CRITICAL: Could not retrieve citizen data of player " + player.getName());
            return 0;
        }

        if (citizen.equals(region.getAdministrator())) {
            return LocationMembership.OWNER;
        }

        int trusted = region.hasTrusted(citizen) ? LocationMembership.TRUSTED : LocationMembership.UNSET;

        if (citizen.hasSettlement() && citizen.getSettlement().hasRegion()) {
            if (region.equals(citizen.getSettlement().getRegion())) {
                return LocationMembership.REGION_RESIDENT | trusted;
            }
        }

        if (region.hasCountry() && citizen.hasSettlement() && citizen.getSettlement().hasCountry()) {
            if (region.getCountry().equals(citizen.getSettlement().getCountry())) {
                return LocationMembership.COUNTRY_RESIDENT | trusted;
            }
        }

        return LocationMembership.FOREIGNER | trusted;
    }

    // *************************************************************
    // Getters
    // *************************************************************

    public boolean isProtectedContainer(Material type) {
        return UnitedLandsConfig.get().protection().containers().contains(type.toString())
                || isTagged(protectedContainerTags, type);
    }

    public boolean isProtectedUseBlock(Material type) {
        return UnitedLandsConfig.get().protection().useBlocks().contains(type.toString())
                || isTagged(protectedUseBlockTags, type);
    }

    public boolean isProtectedSwitch(Material type) {
        return UnitedLandsConfig.get().protection().switchBlocks().contains(type.toString())
                || isTagged(protectedSwitchTags, type);
    }

    private boolean isTagged(List<Tag<Material>> tags, Material type) {
        for (var tag : tags) {
            if (tag.isTagged(type))
                return true;
        }
        return false;
    }

    public boolean hasPlotBehavior(Location location, PlotTypeBehavior behavior) {
        var chunk = UnitedLandsDataManager.instance()
                .getSettlementChunk(CoordinateUtils.locationToChunkCoordinates(location));
        return chunk != null && chunk.hasPlotBehavior(behavior);
    }

    public boolean isInBankPlot(Player player, Settlement settlement) {
        if (!UnitedLandsConfig.get().economy().requireBankPlot())
            return true;
        var chunk = UnitedLandsDataManager.instance()
                .getSettlementChunk(CoordinateUtils.locationToChunkCoordinates(player.getLocation()));
        return chunk != null && chunk.hasPlotBehavior(PlotTypeBehavior.BANK)
                && settlement.equals(chunk.getSettlement());
    }

    public boolean isInBankPlot(Player player, Country country) {
        if (!UnitedLandsConfig.get().economy().requireBankPlot())
            return true;
        var chunk = UnitedLandsDataManager.instance()
                .getSettlementChunk(CoordinateUtils.locationToChunkCoordinates(player.getLocation()));
        if (chunk == null || !chunk.hasPlotBehavior(PlotTypeBehavior.BANK))
            return false;
        var chunkSettlement = chunk.getSettlement();
        return chunkSettlement != null && chunkSettlement.hasCountry() && country.equals(chunkSettlement.getCountry());
    }

    public PlotType getPlotType(String name) {
        if (name == null)
            return null;
        return plotTypes.get(name);
    }

}
