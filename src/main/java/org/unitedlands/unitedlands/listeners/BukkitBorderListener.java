package org.unitedlands.unitedlands.listeners;

import java.util.List;

import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.data.Directional;
import org.bukkit.entity.Enemy;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Projectile;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBurnEvent;
import org.bukkit.event.block.BlockDispenseEvent;
import org.bukkit.event.block.BlockFromToEvent;
import org.bukkit.event.block.BlockIgniteEvent;
import org.bukkit.event.block.BlockPistonExtendEvent;
import org.bukkit.event.block.BlockPistonRetractEvent;
import org.bukkit.event.entity.EntityChangeBlockEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityInteractEvent;
import org.bukkit.event.hanging.HangingBreakByEntityEvent;
import org.bukkit.event.vehicle.VehicleDamageEvent;
import org.bukkit.event.vehicle.VehicleDestroyEvent;
import org.bukkit.projectiles.BlockProjectileSource;
import org.unitedlands.annotations.UnitedListener;
import org.unitedlands.unitedlands.classes.Settlement;
import org.unitedlands.unitedlands.managers.UnitedLandsDataManager;

@UnitedListener
public class BukkitBorderListener implements Listener {

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onBlockBurn(BlockBurnEvent event) {
        var block = event.getBlock();
        if (!BukkitExplosionListener.isFireAllowed(block.getLocation())) {
            event.setCancelled(true);
            return;
        }
        var source = event.getIgnitingBlock();
        if (source != null && entersOtherSettlement(source, block))
            event.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onBlockIgnite(BlockIgniteEvent event) {
        if (event.getPlayer() != null)
            return;
        var block = event.getBlock();
        if (!BukkitExplosionListener.isFireAllowed(block.getLocation())) {
            event.setCancelled(true);
            return;
        }
        var source = event.getIgnitingBlock();
        if (source != null && entersOtherSettlement(source, block))
            event.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onLiquidFlow(BlockFromToEvent event) {
        if (entersOtherSettlement(event.getBlock(), event.getToBlock()))
            event.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onPistonExtend(BlockPistonExtendEvent event) {
        if (movesAcrossBorder(event.getBlock(), event.getBlocks(), event.getDirection()))
            event.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onPistonRetract(BlockPistonRetractEvent event) {
        if (movesAcrossBorder(event.getBlock(), event.getBlocks(), event.getDirection()))
            event.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onDispense(BlockDispenseEvent event) {
        var block = event.getBlock();
        if (block.getType() != Material.DISPENSER || !(block.getBlockData() instanceof Directional directional))
            return;
        if (entersOtherSettlement(block, block.getRelative(directional.getFacing())))
            event.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onDispensedProjectileDamage(EntityDamageByEntityEvent event) {
        if (!(event.getEntity() instanceof Enemy) && firedIntoOtherSettlement(event.getDamager(), event.getEntity().getLocation().getBlock()))
            event.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onDispensedProjectileHangingBreak(HangingBreakByEntityEvent event) {
        if (firedIntoOtherSettlement(event.getRemover(), event.getEntity().getLocation().getBlock()))
            event.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onDispensedProjectileVehicleDamage(VehicleDamageEvent event) {
        if (firedIntoOtherSettlement(event.getAttacker(), event.getVehicle().getLocation().getBlock()))
            event.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onDispensedProjectileVehicleDestroy(VehicleDestroyEvent event) {
        if (firedIntoOtherSettlement(event.getAttacker(), event.getVehicle().getLocation().getBlock()))
            event.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onDispensedProjectileChangeBlock(EntityChangeBlockEvent event) {
        if (firedIntoOtherSettlement(event.getEntity(), event.getBlock()))
            event.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onDispensedProjectileInteract(EntityInteractEvent event) {
        if (firedIntoOtherSettlement(event.getEntity(), event.getBlock()))
            event.setCancelled(true);
    }

    private boolean firedIntoOtherSettlement(Entity damager, Block target) {
        if (!(damager instanceof Projectile projectile)
                || !(projectile.getShooter() instanceof BlockProjectileSource source))
            return false;
        return entersOtherSettlement(source.getBlock(), target);
    }

    private boolean movesAcrossBorder(Block piston, List<Block> blocks, BlockFace direction) {
        if (blocks.isEmpty())
            return false;
        var owner = settlementAt(piston);
        for (var block : blocks) {
            if (isForeign(block, piston, owner) || isForeign(block.getRelative(direction), piston, owner))
                return true;
        }
        return false;
    }

    private boolean entersOtherSettlement(Block from, Block to) {
        if (sameChunk(from, to))
            return false;
        var target = settlementAt(to);
        return target != null && target != settlementAt(from);
    }

    private boolean isForeign(Block block, Block origin, Settlement owner) {
        if (sameChunk(block, origin))
            return false;
        var settlement = settlementAt(block);
        return settlement != null && settlement != owner;
    }

    private boolean sameChunk(Block a, Block b) {
        return (a.getX() >> 4) == (b.getX() >> 4) && (a.getZ() >> 4) == (b.getZ() >> 4)
                && a.getWorld().equals(b.getWorld());
    }

    private Settlement settlementAt(Block block) {
        return UnitedLandsDataManager.instance().getSettlement(block.getLocation());
    }

}
