package org.unitedlands.unitedlands.listeners;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.bukkit.Location;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Minecart;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerTeleportEvent;
import org.bukkit.event.vehicle.VehicleMoveEvent;
import org.unitedlands.annotations.UnitedListener;
import org.unitedlands.unitedlands.classes.BankRecordTransactionType;
import org.unitedlands.unitedlands.classes.Citizen;
import org.unitedlands.unitedlands.classes.PlaytimeRecord;
import org.unitedlands.unitedlands.classes.Region;
import org.unitedlands.unitedlands.classes.Settlement;
import org.unitedlands.unitedlands.classes.SettlementChunk;
import org.unitedlands.unitedlands.classes.configs.UnitedLandsConfig;
import org.unitedlands.unitedlands.classes.events.base.PlayerChangeChunkEvent;
import org.unitedlands.unitedlands.classes.events.citizen.CitizenCreatedEvent;
import org.unitedlands.unitedlands.classes.events.player.PlayerEnterRegionEvent;
import org.unitedlands.unitedlands.classes.events.player.PlayerEnterSettlementEvent;
import org.unitedlands.unitedlands.classes.events.player.PlayerExitRegionEvent;
import org.unitedlands.unitedlands.classes.events.player.PlayerExitSettlementEvent;
import org.unitedlands.unitedlands.managers.UnitedLandsDataManager;
import org.unitedlands.unitedlands.managers.UnitedLandsEconomyManager;
import org.unitedlands.unitedlands.managers.ChatChannelManager;
import org.unitedlands.unitedlands.managers.ConfirmationManager;
import org.unitedlands.unitedlands.managers.FlightManager;
import org.unitedlands.unitedlands.managers.PermissionManager;
import org.unitedlands.unitedlands.managers.PlayerCacheManager;
import org.unitedlands.unitedlands.utils.CoordinateUtils;
import org.unitedlands.utils.United;

@UnitedListener 
public class BukkitPlayerMovementListener implements Listener {

    private Map<UUID, Long> logons = new HashMap<>();
    private Map<UUID, Location> processedTeleports = new HashMap<>();
    private Map<UUID, Location> processedMoves = new HashMap<>();

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onPlayerJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        updateCitizenRecord(player);
        updatePlayerLocation(player, null, player.getLocation());
        ChatChannelManager.instance().registerPlayer(player);
        logons.put(player.getUniqueId(), System.currentTimeMillis());
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onPlayerQuit(PlayerQuitEvent event) {
        Player player = event.getPlayer();
        stopAutoclaim(player, false);
        updatePlayerLocation(player, player.getLocation(), null);
        ChatChannelManager.instance().unregisterPlayer(player);
        updatePlaytime(player);
        PlayerCacheManager.instance().removePlayerCache(player);
        ConfirmationManager.instance().clearConfirmations(player.getUniqueId());
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onPlayerTeleport(PlayerTeleportEvent event) {
        Player player = event.getPlayer();
        stopAutoclaim(player, true);
        processMove(processedTeleports, event);
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onPlayerTeleportResult(PlayerTeleportEvent event) {
        resolveMove(processedTeleports, event);
    }

    private void processMove(Map<UUID, Location> processedMoves, PlayerMoveEvent event) {
        if (!updatePlayerLocation(event.getPlayer(), event.getFrom(), event.getTo())) {
            event.setCancelled(true);
            return;
        }
        if (!isSameChunk(event.getFrom(), event.getTo()))
            processedMoves.put(event.getPlayer().getUniqueId(), event.getTo().clone());
    }

    private void resolveMove(Map<UUID, Location> processedMoves, PlayerMoveEvent event) {
        if (processedMoves.isEmpty())
            return;
        var processedTarget = processedMoves.remove(event.getPlayer().getUniqueId());
        if (processedTarget == null)
            return;

        if (event.isCancelled()) {
            updatePlayerLocation(event.getPlayer(), processedTarget, event.getFrom());
        } else if (!isSameChunk(processedTarget, event.getTo())) {
            updatePlayerLocation(event.getPlayer(), processedTarget, event.getTo());
        }
    }

    private boolean isSameChunk(Location first, Location second) {
        return CoordinateUtils.locationToChunkCoordinates(first)
                .equals(CoordinateUtils.locationToChunkCoordinates(second));
    }

    private void stopAutoclaim(Player player, boolean notify) {
        var playerCache = PlayerCacheManager.instance().getPlayerCache(player);
        if (!playerCache.isAutoclaimActive())
            return;
        playerCache.setAutoclaimActive(false);
        playerCache.setAutoclaimSettlement(null);
        if (notify)
            United.messenger().send(player, "player.settlement.autoclaim.switched-off");
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onPlayerMove(PlayerMoveEvent event) {
        if (!event.hasChangedBlock())
            return;
        processMove(processedMoves, event);
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onPlayerMoveResult(PlayerMoveEvent event) {
        resolveMove(processedMoves, event);
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onVehicleMove(VehicleMoveEvent event) {
        if (!(event.getVehicle() instanceof Minecart))
            return;
        var from = event.getFrom();
        var to = event.getTo();
        if ((from.getBlockX() >> 4) == (to.getBlockX() >> 4) && (from.getBlockZ() >> 4) == (to.getBlockZ() >> 4))
            return;

        var vehicle = event.getVehicle();
        if (vehicle.getPassengers().isEmpty())
            return;

        for (var player : collectPlayerPassengers(vehicle, new ArrayList<>())) {
            if (!updatePlayerLocation(player, from, to)) {
                player.leaveVehicle();
                var returnLocation = from.clone();
                returnLocation.setYaw(player.getLocation().getYaw());
                returnLocation.setPitch(player.getLocation().getPitch());
                player.teleport(returnLocation);
            }
        }
    }

    private List<Player> collectPlayerPassengers(Entity entity, List<Player> players) {
        for (var passenger : entity.getPassengers()) {
            if (passenger instanceof Player player)
                players.add(player);
            collectPlayerPassengers(passenger, players);
        }
        return players;
    }

    private void updatePlaytime(Player player) {
        var logon = logons.get(player.getUniqueId());
        if (logon == null) {
            United.logger().error("Could not retrieve logon time of player " + player.getUniqueId());
            return;
        }

        var playtime = System.currentTimeMillis() - logon;
        if (playtime < UnitedLandsConfig.get().general().playtimeRecordThreshold() * 1000) {
            United.logger().info("Playtime of player " + player.getUniqueId() + " below threshold, skiping.");
            return;
        }

        PlaytimeRecord record = new PlaytimeRecord();
        record.setUuid(UUID.randomUUID());
        record.setPlayerUuid(player.getUniqueId());
        record.setLogon(logon);
        record.setLogoff(System.currentTimeMillis());
        record.setPlaytime(playtime);
        UnitedLandsDataManager.instance().createPlaytimeRecordDbData(record);

        Citizen citizen = UnitedLandsDataManager.instance().getCitizen(player);
        if (citizen == null) {
            United.logger().error("Could not retrieve citizen data of player " + player.getUniqueId());
            return;
        }
        citizen.setTotalPlaytime(citizen.getTotalPlaytime() + playtime);
        citizen.save();

        logons.remove(player.getUniqueId());
    }

    private void updateCitizenRecord(Player player) {
        Citizen citizen = UnitedLandsDataManager.instance().getCitizen(player);
        if (citizen == null) {
            citizen = new Citizen(player);
            citizen.setJoined(System.currentTimeMillis());
            citizen.setName(player.getName());
            citizen.setPlayer(player);
            citizen.setLastLogon(System.currentTimeMillis());

            (new CitizenCreatedEvent(citizen)).callEvent();

            UnitedLandsDataManager.instance().createCitizenDbData(citizen);
            UnitedLandsEconomyManager.instance().createAccount(player.getUniqueId(), player.getName());

            // TODO: move initial funds to config
            UnitedLandsEconomyManager.instance().deposit(player.getUniqueId(), 5000, BankRecordTransactionType.SYSTEM, "New player funds");
        } else {
            citizen.setName(player.getName());
            citizen.setPlayer(player);
            citizen.setLastLogon(System.currentTimeMillis());
            citizen.save();
        }

    }

    private boolean updatePlayerLocation(Player player, Location from, Location to) {

        var fromChunkCoords = from != null ? CoordinateUtils.locationToChunkCoordinates(from) : null;
        var toChunkCoords = to != null ? CoordinateUtils.locationToChunkCoordinates(to) : null;

        if (fromChunkCoords == null || !fromChunkCoords.equals(toChunkCoords)) {

            var playerCache = PlayerCacheManager.instance().getPlayerCache(player);

            // Check if the player is autoclaiming

            if (to != null && playerCache.isAutoclaimActive()) {
                var autoclaimSettlement = playerCache.getAutoclaimSettlement();
                var citizen = UnitedLandsDataManager.instance().getCitizen(player);
                if (autoclaimSettlement == null
                        || UnitedLandsDataManager.instance().getSettlement(autoclaimSettlement.getUuid()) != autoclaimSettlement
                        || citizen == null
                        || !autoclaimSettlement.equals(citizen.getSettlement())
                        || autoclaimSettlement.isBankrupt()
                        || !PermissionManager.instance().hasRankPermission("settlement.claim", citizen)
                        || !UnitedLandsConfig.get().general().worlds().contains(to.getWorld().getName())) {
                    playerCache.setAutoclaimActive(false);
                    playerCache.setAutoclaimSettlement(null);
                    United.messenger().send(player, "player.settlement.autoclaim.stopped");
                } else {
                    autoclaimSettlement.tryClaimChunk(player, to);
                }
            }
            
            // Settlement handling

            boolean enteredSettlement = false;
            boolean leftSettlement = false;
            Settlement lastSettlement = null;
            SettlementChunk settlementChunk = to != null ? UnitedLandsDataManager.instance().getSettlementChunk(toChunkCoords) : null;

            if (settlementChunk != null) {

                // The new chunk is in a settlement. See if the player was already in this
                // settlement before, or if he just entered.

                if (playerCache.getCachedSettlement() != null) {
                    // The player was in a settlement before. See if he entered a new one (if the
                    // settlements are bordering each other)
                    if (!settlementChunk.getSettlement().equals(playerCache.getCachedSettlement())) {
                        // The player left one settlement and entered a new one.
                        enteredSettlement = true;
                        leftSettlement = true;
                        lastSettlement = playerCache.getCachedSettlement();
                    }
                } else {
                    // The player entered from the wilderness.
                    enteredSettlement = true;
                }
            } else {
                // Entered the wilderness
                if (playerCache.getCachedSettlementChunk() != null) {
                    // Entered wilderness from a settlement
                    leftSettlement = true;
                    lastSettlement = playerCache.getCachedSettlement();
                }
            }

            if (enteredSettlement) {
                var enterSettlementEvent = new PlayerEnterSettlementEvent(to, settlementChunk.getSettlement(), player);
                enterSettlementEvent.callEvent();
                if (enterSettlementEvent.isCancelled())
                    return false;
            }
            if (leftSettlement) {
                var exitSettlementEvent = new PlayerExitSettlementEvent(lastSettlement, player);
                exitSettlementEvent.callEvent();
                if (exitSettlementEvent.isCancelled())
                    return false;
            }

            // Region handling

            boolean enteredRegion = false;
            boolean leftRegion = false;
            Region lastRegion = null;

            var region = to != null ? UnitedLandsDataManager.instance()
                    .getRegion(CoordinateUtils.locationToChunkCenterCoordinates(to)) : null;
            if (region != null) {
                // Entered a valid region
                if (!region.equals(playerCache.getCachedRegion())) {
                    // New region is different from cached region
                    enteredRegion = true;
                    if (playerCache.getCachedRegion() != null) {
                        // Entered from a different region
                        leftRegion = true;
                        lastRegion = playerCache.getCachedRegion();
                    }
                }
            } else {
                // Entered a regionless zone
                if (playerCache.getCachedRegion() != null) {
                    // Entered regionless zone from a region
                    leftRegion = true;
                    lastRegion = playerCache.getCachedRegion();
                }
            }

            if (enteredRegion) {

                var enterRegionEvent = new PlayerEnterRegionEvent(region, player);
                if (region.hasCountry())
                    enterRegionEvent.addAdditionalDisplay("<green>" + region.getCountry().getCleanName() + "</green>");
                enterRegionEvent.callEvent();
                if (enterRegionEvent.isCancelled())
                    return false;
            }
            if (leftRegion) {
                var exitRegionEvent = new PlayerExitRegionEvent(lastRegion, player);
                exitRegionEvent.callEvent();
                if (exitRegionEvent.isCancelled())
                    return false;
            }

            // General event

            var chunkChangeEvent = new PlayerChangeChunkEvent(player, from, to, fromChunkCoords, toChunkCoords);
            chunkChangeEvent.callEvent();
            if (chunkChangeEvent.isCancelled())
                return false;

            // Update cache

            if (settlementChunk != null)
                playerCache.updateSettlementChunkCache(toChunkCoords, settlementChunk);
            else
                playerCache.clearSettlementChunkCache();

            if (region != null)
                playerCache.updateRegionCache(region);
            else
                playerCache.clearRegionCache();

            // Check and update flight permission

            if (to != null && UnitedLandsConfig.get().general().flight().enabled()) {
                if (!FlightManager.instance().isAllowedToFly(player, to)) {
                    FlightManager.instance().removeFlight(player, to);
                } else {
                    FlightManager.instance().activateFlight(player);
                }
            }

            playerCache.calculateMemberships();
            return true;

        }

        return true;
    }

}
