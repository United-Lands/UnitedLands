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
import org.bukkit.event.entity.AreaEffectCloudApplyEvent;
import org.bukkit.event.entity.EntityChangeBlockEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityInteractEvent;
import org.bukkit.event.hanging.HangingBreakByEntityEvent;
import org.bukkit.event.vehicle.VehicleDamageEvent;
import org.bukkit.event.vehicle.VehicleDestroyEvent;
import org.bukkit.projectiles.BlockProjectileSource;
import org.unitedlands.annotations.UnitedListener;
import org.unitedlands.unitedlands.classes.GeopolObject;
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
        if (source != null && entersOtherClaim(source, block))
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
        if (source != null && entersOtherClaim(source, block))
            event.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onLiquidFlow(BlockFromToEvent event) {
        if (entersOtherClaim(event.getBlock(), event.getToBlock()))
            event.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onPistonExtend(BlockPistonExtendEvent event) {
        if (movesAcrossBorder(event.getBlock(), event.getBlocks(), event.getDirection()))
            event.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onPistonRetract(BlockPistonRetractEvent event) {
        if (movesAcrossBorder(event.getBlock(), event.getBlocks(), event.getDirection().getOppositeFace()))
            event.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onDispense(BlockDispenseEvent event) {
        var block = event.getBlock();
        if (block.getType() != Material.DISPENSER || !(block.getBlockData() instanceof Directional directional))
            return;
        if (entersOtherClaim(block, block.getRelative(directional.getFacing())))
            event.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onDispensedProjectileDamage(EntityDamageByEntityEvent event) {
        if (!(event.getEntity() instanceof Enemy) && firedIntoOtherClaim(event.getDamager(), event.getEntity().getLocation().getBlock()))
            event.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onDispensedCloudApply(AreaEffectCloudApplyEvent event) {
        if (!(event.getEntity().getSource() instanceof BlockProjectileSource source))
            return;
        event.getAffectedEntities().removeIf(entity -> !(entity instanceof Enemy)
                && entersOtherClaim(source.getBlock(), entity.getLocation().getBlock()));
    }

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onDispensedProjectileHangingBreak(HangingBreakByEntityEvent event) {
        if (firedIntoOtherClaim(event.getRemover(), event.getEntity().getLocation().getBlock()))
            event.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onDispensedProjectileVehicleDamage(VehicleDamageEvent event) {
        if (firedIntoOtherClaim(event.getAttacker(), event.getVehicle().getLocation().getBlock()))
            event.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onDispensedProjectileVehicleDestroy(VehicleDestroyEvent event) {
        if (firedIntoOtherClaim(event.getAttacker(), event.getVehicle().getLocation().getBlock()))
            event.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onDispensedProjectileChangeBlock(EntityChangeBlockEvent event) {
        if (firedIntoOtherClaim(event.getEntity(), event.getBlock()))
            event.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onDispensedProjectileInteract(EntityInteractEvent event) {
        if (firedIntoOtherClaim(event.getEntity(), event.getBlock()))
            event.setCancelled(true);
    }

    private boolean firedIntoOtherClaim(Entity damager, Block target) {
        if (!(damager instanceof Projectile projectile)
                || !(projectile.getShooter() instanceof BlockProjectileSource source))
            return false;
        return entersOtherClaim(source.getBlock(), target);
    }

    private boolean movesAcrossBorder(Block piston, List<Block> blocks, BlockFace direction) {
        if (blocks.isEmpty())
            return false;
        var owner = claimAt(piston);
        for (var block : blocks) {
            if (isForeign(block, piston, owner) || isForeign(block.getRelative(direction), piston, owner))
                return true;
        }
        return false;
    }

    private boolean entersOtherClaim(Block from, Block to) {
        if (sameChunk(from, to))
            return false;
        var target = claimAt(to);
        return target != null && !target.equals(claimAt(from));
    }

    private boolean isForeign(Block block, Block origin, GeopolObject owner) {
        if (sameChunk(block, origin))
            return false;
        var claim = claimAt(block);
        return claim != null && !claim.equals(owner);
    }

    private boolean sameChunk(Block a, Block b) {
        return (a.getX() >> 4) == (b.getX() >> 4) && (a.getZ() >> 4) == (b.getZ() >> 4)
                && a.getWorld().equals(b.getWorld());
    }

    private GeopolObject claimAt(Block block) {
        var location = block.getLocation();
        var settlement = UnitedLandsDataManager.instance().getSettlement(location);
        if (settlement != null)
            return settlement;
        return UnitedLandsDataManager.instance().getRegion(location);
    }

}
