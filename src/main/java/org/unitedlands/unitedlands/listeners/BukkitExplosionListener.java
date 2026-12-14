package org.unitedlands.unitedlands.listeners;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.bukkit.Chunk;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.damage.DamageType;
import org.bukkit.entity.Creeper;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Fireball;
import org.bukkit.entity.TNTPrimed;
import org.bukkit.entity.Wither;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockExplodeEvent;
import org.bukkit.event.block.BlockSpreadEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityExplodeEvent;
import org.bukkit.event.entity.EntityDamageEvent.DamageCause;
import org.bukkit.event.hanging.HangingBreakEvent;
import org.bukkit.event.vehicle.VehicleDamageEvent;
import org.unitedlands.annotations.UnitedListener;
import org.unitedlands.unitedlands.managers.UnitedLandsDataManager;
import org.unitedlands.unitedlands.utils.CoordinateUtils;

@UnitedListener 
public class BukkitExplosionListener implements Listener {

    public BukkitExplosionListener() {
    }

    @EventHandler
    public void onFireSpread(BlockSpreadEvent event) {
        if (!(event.getSource().getType() == Material.FIRE))
            return;
        var location = event.getBlock().getLocation();
        if (!isFireAllowed(location)) {
            event.setCancelled(true);
            return;
        }
    }

    @EventHandler
    public void onBlockExplode(BlockExplodeEvent event) {
        filterProtectedBlocks(event.blockList());
    }

    @EventHandler
    public void onEntityExplode(EntityExplodeEvent event) {
        filterProtectedBlocks(event.blockList());
    }

    private void filterProtectedBlocks(List<Block> blocks) {
        if (blocks.isEmpty())
            return;
        Map<Long, Boolean> allowedByChunk = new HashMap<>();
        blocks.removeIf(block -> !allowedByChunk.computeIfAbsent(
                Chunk.getChunkKey(block.getX() >> 4, block.getZ() >> 4),
                k -> isExplosionAllowed(block.getLocation())));
    }

    @EventHandler
    public void onHangingBreakByExplosion(HangingBreakEvent event) {
        if (event.getCause() != HangingBreakEvent.RemoveCause.EXPLOSION)
            return;
        if (!isExplosionAllowed(event.getEntity().getLocation()))
            event.setCancelled(true);
    }

    @EventHandler
    public void onEntityDamagedByExplosion(EntityDamageEvent event) {
        if (!(event.getCause() == DamageCause.BLOCK_EXPLOSION || event.getCause() == DamageCause.ENTITY_EXPLOSION))
            return;

        var location = event.getEntity().getLocation();
        if (!isExplosionAllowed(location)) {
            event.setCancelled(true);
            return;
        }
    }

    @EventHandler
    public void onVehicleDamageByExplosion(VehicleDamageEvent event) {
        // Weg 1: Über das moderne DamageSource-System (Paper)
        if (event.getDamageSource().getDamageType() == DamageType.EXPLOSION ||
                event.getDamageSource().getDamageType() == DamageType.PLAYER_EXPLOSION) {
            if (!isExplosionAllowed(event.getVehicle().getLocation())) {
                event.setCancelled(true);
                return;
            }
        }
        Entity attacker = event.getAttacker();
        if (attacker == null ||
                attacker instanceof Creeper ||
                attacker instanceof TNTPrimed ||
                attacker instanceof Fireball ||
                attacker instanceof Wither) {
            if (!isExplosionAllowed(event.getVehicle().getLocation())) {
                event.setCancelled(true);
                return;
            }
        }

    }

    private boolean isExplosionAllowed(Location location) {
        var chunkCoordinates = CoordinateUtils.locationToChunkCoordinates(location);
        var settlementchunk = UnitedLandsDataManager.instance().getSettlementChunk(chunkCoordinates);
        if (settlementchunk != null) {
            if (!settlementchunk.allowExplosions()) {
                return false;
            }
        } else {
            var region = UnitedLandsDataManager.instance()
                    .getRegion(CoordinateUtils.locationToChunkCenterCoordinates(location));
            if (region != null) {
                if (!region.allowExplosions()) {
                    return false;
                }
            }
        }
        return true;
    }

    static boolean isFireAllowed(Location location) {
        var chunkCoordinates = CoordinateUtils.locationToChunkCoordinates(location);
        var settlementchunk = UnitedLandsDataManager.instance().getSettlementChunk(chunkCoordinates);
        if (settlementchunk != null) {
            if (!settlementchunk.allowFire()) {
                return false;
            }
        } else {
            var region = UnitedLandsDataManager.instance()
                    .getRegion(CoordinateUtils.locationToChunkCenterCoordinates(location));
            if (region != null) {
                if (!region.allowFire()) {
                    return false;
                }
            }
        }
        return true;
    }

}
