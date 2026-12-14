package org.unitedlands.unitedlands.managers;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitTask;
import org.unitedlands.unitedlands.UnitedLands;
import org.unitedlands.unitedlands.classes.configs.UnitedLandsConfig;
import org.unitedlands.unitedlands.utils.CoordinateUtils;
import org.unitedlands.utils.United;

public class FlightManager {
    private static FlightManager instance;

    public static FlightManager instance() {
        return instance;
    }

    private static final int MAX_FALL_PROTECTION_TICKS = 60 * 20;

    private Map<UUID, BukkitTask> fallProtectionTasks = new HashMap<>();
    private Map<UUID, BukkitTask> removalTasks = new HashMap<>();

    public FlightManager() {
        instance = this;
        startFlightCheckTask();
    }

    private void startFlightCheckTask() {
        long interval = Math.max(1, UnitedLandsConfig.get().general().flight().checkInterval()) * 20L;
        Bukkit.getScheduler().runTaskTimer(UnitedLands.instance(), this::checkFlyingPlayers, interval, interval);
    }

    private void checkFlyingPlayers() {
        if (!UnitedLandsConfig.get().general().flight().enabled())
            return;
        for (var player : Bukkit.getOnlinePlayers()) {
            if (!player.getAllowFlight())
                continue;
            if (!isAllowedToFly(player, player.getLocation()))
                removeFlight(player, player.getLocation());
        }
    }

    private boolean isFlightManaged(Player player) {
        var gameMode = player.getGameMode();
        return gameMode == GameMode.SURVIVAL || gameMode == GameMode.ADVENTURE;
    }

    public void activateFlight(Player player) {
        if (!player.getAllowFlight()) {
            United.logger().info("Activating flight permissions for player " + player);
            player.setAllowFlight(true);
        }
    }

    public boolean isAllowedToFly(Player player, Location location) {

        if (PermissionManager.instance().hasGlobalOverrides(player)) {
            return true;
        }

        // See is player is in UL-managed world
        if (!UnitedLandsConfig.get().general().worlds().contains(location.getWorld().getName())) {
            // Return check for dimension override
            return PermissionManager.instance().hasAnyPermission(player,
                    UnitedLandsConfig.get().general().flight().dimensionOverridePermissions());
        }

        // Check general flight permissions
        if (!PermissionManager.instance().hasAnyPermission(player,
                UnitedLandsConfig.get().general().flight().permissions())) {
            return false;
        }

        // Check if player is in town or wilderness
        var settlementChunk = UnitedLandsDataManager.instance()
                .getSettlementChunk(CoordinateUtils.locationToChunkCoordinates(location));
        if (settlementChunk != null) {
            var settlement = settlementChunk.getSettlement();

            // Player might be a moderator with overrides
            if (PermissionManager.instance().hasAnyPermission(player,
                    UnitedLandsConfig.get().general().flight().anySettlementOverridePermissions()))
                return true;

            // Check if player is citizen or has trust
            if (settlement.hasCitizen(player)) {
                return true;
            }
            if (settlement.hasTrusted(player)) {
                return true;
            }

            return false;
        }

        // Return hceck for wilderness override
        return PermissionManager.instance().hasAnyPermission(player,
                UnitedLandsConfig.get().general().flight().wildernessOverridePermissions());
    }

    public void removeFlight(Player player, Location location) {

        if (!isFlightManaged(player))
            return;

        // Player already not allowed to fly
        if (!player.getAllowFlight() && !player.isFlying())
            return;

        var uuid = player.getUniqueId();

        if (player.isFlying() && isInSettlement(location)) {
            cancelTask(removalTasks, uuid);
            disableFlight(player);
            return;
        }

        // Don't schedule twice
        if (removalTasks.containsKey(uuid))
            return;

        if (player.isFlying()) {
            // Remove flight 5 seconds after leaving allowed flight zone
            var removalTask = Bukkit.getScheduler().runTaskLater(UnitedLands.instance(), () -> {
                removalTasks.remove(uuid);
                var onlinePlayer = Bukkit.getPlayer(uuid);
                if (onlinePlayer != null)
                    deactivateFlight(onlinePlayer);
            }, 5 * 20L);
            removalTasks.put(uuid, removalTask);
            United.messenger().send(player, "player.flight.removing");
        } else {
            player.setAllowFlight(false);
        }
    }

    public void deactivateFlight(Player player) {

        cancelTask(removalTasks, player.getUniqueId());

        if (!player.isOnline() || !isFlightManaged(player))
            return;

        // Player may have returned to an allowed flight zone
        if (isAllowedToFly(player, player.getLocation()))
            return;

        if (player.getAllowFlight())
            disableFlight(player);

    }

    private void disableFlight(Player player) {
        United.logger().info("Deactivating flight permissions for player " + player);
        boolean wasFlying = player.isFlying();
        player.setAllowFlight(false);
        if (wasFlying)
            protectPlayerFromFallDamage(player);
        United.messenger().send(player, "player.flight.removed");
    }

    private boolean isInSettlement(Location location) {
        return UnitedLandsDataManager.instance()
                .getSettlementChunk(CoordinateUtils.locationToChunkCoordinates(location)) != null;
    }

    private void protectPlayerFromFallDamage(Player player) {
        var uuid = player.getUniqueId();
        cancelTask(fallProtectionTasks, uuid);
        int startTick = Bukkit.getCurrentTick();
        var task = Bukkit.getScheduler().runTaskTimer(UnitedLands.instance(), () -> {
            var onlinePlayer = Bukkit.getPlayer(uuid);
            if (onlinePlayer == null || hasLanded(onlinePlayer)
                    || Bukkit.getCurrentTick() - startTick > MAX_FALL_PROTECTION_TICKS)
                cancelTask(fallProtectionTasks, uuid);
        }, 10L, 10L);
        fallProtectionTasks.put(uuid, task);
    }

    // Not marked for removal since 1.16.1 and doesn't give any advantage even if
    // the player were to spoof their isOnGround() status, so safe to suppress
    @SuppressWarnings("deprecation")
    private boolean hasLanded(Player player) {
        return (player.isOnGround() || player.isInWater()) && player.getFallDistance() == 0;
    }

    public boolean consumeFallProtection(Player player) {
        var uuid = player.getUniqueId();
        if (!fallProtectionTasks.containsKey(uuid))
            return false;
        cancelTask(fallProtectionTasks, uuid);
        return true;
    }

    private void cancelTask(Map<UUID, BukkitTask> tasks, UUID uuid) {
        var task = tasks.remove(uuid);
        if (task != null)
            task.cancel();
    }

    public void clearPlayer(UUID uuid) {
        cancelTask(removalTasks, uuid);
        cancelTask(fallProtectionTasks, uuid);
    }

    // Optional auto-triggering, but might be unreliable and interfere with PVP, so
    // deactivate for now

    // @EventHandler
    // private void onFlightToggle(PlayerToggleFlightEvent event) {
    // if (!event.isFlying()) {
    // var player = event.getPlayer();
    // if (!FlightManager.instance().isAllowedToFly(player,
    // PlayerCacheManager.instance().getPlayerCache(player))) {
    // United.messenger().send(player, "player.flight.no-permission");
    // event.setCancelled(true);
    // }
    // }
    // }

}
