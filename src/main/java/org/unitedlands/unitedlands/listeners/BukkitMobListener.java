package org.unitedlands.unitedlands.listeners;

import org.bukkit.entity.Enemy;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Projectile;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.CreatureSpawnEvent;
import org.bukkit.event.entity.CreatureSpawnEvent.SpawnReason;
import org.bukkit.event.entity.EntityChangeBlockEvent;
import org.unitedlands.annotations.UnitedListener;
import org.unitedlands.unitedlands.classes.LocationMembership;
import org.unitedlands.unitedlands.classes.PermissionHolder;
import org.unitedlands.unitedlands.classes.PermissionType;
import org.unitedlands.unitedlands.classes.configs.UnitedLandsConfig;
import org.unitedlands.unitedlands.managers.PermissionManager;
import org.unitedlands.unitedlands.managers.UnitedLandsDataManager;
import org.unitedlands.unitedlands.utils.CoordinateUtils;

@UnitedListener 
public class BukkitMobListener implements Listener {

    public BukkitMobListener() {
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onCreatureSpawn(CreatureSpawnEvent event) {

        if (event.getSpawnReason() == SpawnReason.CUSTOM || event.getSpawnReason() == SpawnReason.COMMAND)
            return;

        var creatureType = event.getEntityType().toString();

        var isMonster = UnitedLandsConfig.get().protection().monsters().contains(creatureType);
        var isAnimal = UnitedLandsConfig.get().protection().animals().contains(creatureType);

        if (!isMonster && !isAnimal)
            return;

        var location = event.getLocation();
        var chunkCoordinates = CoordinateUtils.locationToChunkCoordinates(location);

        var settlementChunk = UnitedLandsDataManager.instance().getSettlementChunk(chunkCoordinates);
        if (settlementChunk != null) {
            if (!settlementChunk.allowMonsters() && isMonster) {
                event.setCancelled(true);
                return;
            }
            if (!settlementChunk.allowAnimals() && isAnimal) {
                event.setCancelled(true);
                return;
            }
        } else {
            var region = UnitedLandsDataManager.instance()
                    .getRegion(CoordinateUtils.locationToChunkCenterCoordinates(location));
            if (region != null) {
                if (!region.allowMonsters() && isMonster) {
                    event.setCancelled(true);
                    return;
                }
                if (!region.allowAnimals() && isAnimal) {
                    event.setCancelled(true);
                    return;
                }
            }
        }

    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onMobChangeBlock(EntityChangeBlockEvent event) {
        if (!isHostile(event.getEntity()))
            return;

        var location = event.getBlock().getLocation();
        PermissionHolder holder = UnitedLandsDataManager.instance()
                .getSettlementChunk(CoordinateUtils.locationToChunkCoordinates(location));
        if (holder == null)
            holder = UnitedLandsDataManager.instance()
                    .getRegion(CoordinateUtils.locationToChunkCenterCoordinates(location));
        if (holder == null)
            return;

        if (!PermissionManager.instance().hasLocationPermissions(holder, LocationMembership.FOREIGNER,
                PermissionType.BREAK))
            event.setCancelled(true);
    }

    private boolean isHostile(Entity entity) {
        if (entity instanceof Enemy)
            return true;
        return entity instanceof Projectile projectile && projectile.getShooter() instanceof Enemy;
    }

}
