package org.unitedlands.unitedlands.managers;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.unitedlands.unitedlands.UnitedLands;
import org.unitedlands.unitedlands.classes.Coordinates;
import org.unitedlands.unitedlands.classes.PlayerCache;
import org.unitedlands.unitedlands.classes.Region;
import org.unitedlands.unitedlands.classes.Settlement;
import org.unitedlands.unitedlands.classes.SettlementChunk;
import org.unitedlands.unitedlands.utils.CoordinateUtils;

public class PlayerCacheManager {

    private static PlayerCacheManager instance;

    public static PlayerCacheManager instance() {
        return instance;
    }

    private Map<UUID, PlayerCache> playerCache = new HashMap<>();

    public PlayerCacheManager() {
        instance = this;
    }

    public PlayerCache getPlayerCache(Player player) {
        if (!player.isOnline())
            return new PlayerCache(player);
        return playerCache.computeIfAbsent(player.getUniqueId(), k -> new PlayerCache(player));
    }

    public void removePlayerCache(Player player) {
        playerCache.remove(player.getUniqueId());
    }

    // Cache clearing (e.g. when a settlement is removed)

    public void clearOnlinePlayerCaches() {
        for (var player : Bukkit.getOnlinePlayers())
            clearCache(player);
    }

    public void clearPlayerCachesForSettlementChunk(SettlementChunk chunk) {
        var caches = new HashSet<>(
                playerCache.values().stream().filter(c -> chunk.equals(c.getCachedSettlementChunk())).toList());
        clearCaches(caches);
    }

    public void clearPlayerCachesForSettlement(Settlement settlement) {
        var caches = new HashSet<>(
                playerCache.values().stream().filter(c -> settlement.equals(c.getCachedSettlement())).toList());
        clearCaches(caches);
    }

    public void clearPlayerCachesForRegion(Region region) {
        var caches = new HashSet<>(
                playerCache.values().stream().filter(c -> region.equals(c.getCachedRegion())).toList());
        clearCaches(caches);
    }

    public void clearCaches(Set<PlayerCache> caches) {
        for (var cache : caches) {
            cache.clearSettlementChunkCache();
            cache.clearRegionCache();
        }
    }

    public void clearCache(Player player) {
        var playerCache = getPlayerCache(player);
        playerCache.clearSettlementChunkCache();
        playerCache.clearRegionCache();
    }

    // Cache refreshing (e.g. when permissions change)

    public void refreshMembershipsForSettlementChunk(SettlementChunk chunk) {
        var caches = new HashSet<>(
                playerCache.values().stream().filter(c -> chunk.equals(c.getCachedSettlementChunk())).toList());
        refreshMemberships(caches);
    }

    public void refreshMembershipsForSettlement(Settlement settlement) {
        var caches = new HashSet<>(
                playerCache.values().stream().filter(c -> settlement.equals(c.getCachedSettlement())).toList());
        refreshMemberships(caches);
    }

    public void refreshMembershipsForRegion(Region region) {
        var caches = new HashSet<>(
                playerCache.values().stream().filter(c -> region.equals(c.getCachedRegion())).toList());
        refreshMemberships(caches);
    }

    public void refreshAllMemberships() {
        if (Bukkit.getOnlinePlayers().isEmpty())
            return;
        if (!Bukkit.isPrimaryThread()) {
            Bukkit.getScheduler().runTask(UnitedLands.instance(), this::refreshAllMemberships);
            return;
        }
        for (var player : Bukkit.getOnlinePlayers())
            getPlayerCache(player).calculateMemberships();
    }

    public void refreshMemberships(UUID playerId) {
        if (!Bukkit.isPrimaryThread()) {
            Bukkit.getScheduler().runTask(UnitedLands.instance(), () -> refreshMemberships(playerId));
            return;
        }
        var cache = playerCache.get(playerId);
        if (cache != null)
            cache.calculateMemberships();
    }

    public void refreshMemberships(Set<PlayerCache> caches) {
        for (var cache : caches) {
            cache.calculateMemberships();
        }
    }

    // Cache rebuilding
    
    public void rebuildCache(Player player) {
        var playerCache = getPlayerCache(player);
        var location = player.getLocation();

        var coords = CoordinateUtils.locationToChunkCoordinates(location);
        var settlementChunk = UnitedLandsDataManager.instance().getSettlementChunk(coords);
        if (settlementChunk != null) {
            playerCache.updateSettlementChunkCache(coords, settlementChunk);
        } else {
            playerCache.clearSettlementChunkCache();
        }

        var region = UnitedLandsDataManager.instance()
                .getRegion(CoordinateUtils.locationToChunkCenterCoordinates(location));
        if (region != null) {
            playerCache.updateRegionCache(region);
        } else {
            playerCache.clearRegionCache();
        }

        playerCache.calculateMemberships();
    }

    public void rebuildCachesInChunk(Coordinates chunkCoordinates) {
        if (Bukkit.getOnlinePlayers().isEmpty())
            return;
        if (!Bukkit.isPrimaryThread()) {
            Bukkit.getScheduler().runTask(UnitedLands.instance(), () -> rebuildCachesInChunk(chunkCoordinates));
            return;
        }
        for (var player : Bukkit.getOnlinePlayers()) {
            var location = player.getLocation();
            if ((location.getBlockX() >> 4) == chunkCoordinates.getX()
                    && (location.getBlockZ() >> 4) == chunkCoordinates.getZ()
                    && location.getWorld().getName().equals(chunkCoordinates.getWorldName()))
                rebuildCache(player);
        }
    }

    public void rebuildOnlinePlayerCaches() {
        if (Bukkit.getOnlinePlayers().isEmpty())
            return;
        if (!Bukkit.isPrimaryThread()) {
            Bukkit.getScheduler().runTask(UnitedLands.instance(), this::rebuildOnlinePlayerCaches);
            return;
        }
        for (var player : Bukkit.getOnlinePlayers())
            rebuildCache(player);
    }

}
