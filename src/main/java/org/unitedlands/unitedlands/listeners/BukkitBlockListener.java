package org.unitedlands.unitedlands.listeners;

import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Tag;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.event.Cancellable;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockFertilizeEvent;
import org.bukkit.event.block.BlockIgniteEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.block.SignChangeEvent;
import org.bukkit.event.entity.EntityChangeBlockEvent;
import org.bukkit.event.entity.EntityInteractEvent;
import org.bukkit.event.entity.EntityPlaceEvent;
import org.bukkit.event.hanging.HangingBreakByEntityEvent;
import org.bukkit.event.hanging.HangingPlaceEvent;
import org.bukkit.event.player.PlayerArmorStandManipulateEvent;
import org.bukkit.event.player.PlayerBucketEmptyEvent;
import org.bukkit.event.player.PlayerBucketFillEvent;
import org.bukkit.event.player.PlayerFishEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.vehicle.VehicleDamageEvent;
import org.bukkit.event.vehicle.VehicleDestroyEvent;
import org.unitedlands.annotations.UnitedListener;
import org.unitedlands.unitedlands.classes.PermissionType;
import org.unitedlands.unitedlands.classes.PlotTypeBehavior;
import org.unitedlands.unitedlands.classes.configs.UnitedLandsConfig;
import org.unitedlands.unitedlands.managers.PermissionManager;
import org.unitedlands.utils.United;

import io.papermc.paper.event.player.PlayerItemFrameChangeEvent;

@UnitedListener 
public class BukkitBlockListener implements Listener {

    public BukkitBlockListener() {
    }

    // Break listeners

    @EventHandler(priority = EventPriority.NORMAL, ignoreCancelled = true)
    public void onBlockBreak(BlockBreakEvent event) {
        handleBreak(event.getPlayer(), event.getBlock().getLocation(), event.getBlock().getType(), event);
    }

    @EventHandler(priority = EventPriority.NORMAL, ignoreCancelled = true)
    public void onItemFrameRemove(PlayerItemFrameChangeEvent event) {
        if (event.getAction() == PlayerItemFrameChangeEvent.ItemFrameChangeAction.REMOVE) {
            handleBreak(event.getPlayer(), event.getItemFrame().getLocation(), materialOf(event.getItemFrame()), event);
        }
    }

    @EventHandler(priority = EventPriority.NORMAL, ignoreCancelled = true)
    public void onBucketFill(PlayerBucketFillEvent event) {
        handleBreak(event.getPlayer(), event.getBlock().getLocation(), event.getBlock().getType(), event);
    }

    @EventHandler(priority = EventPriority.NORMAL, ignoreCancelled = true)
    public void onHangingBreak(HangingBreakByEntityEvent event) {
        var player = playerOf(event.getRemover());
        if (player != null)
            handleBreak(player, event.getEntity().getLocation(), materialOf(event.getEntity()), event);
    }

    @EventHandler(priority = EventPriority.NORMAL, ignoreCancelled = true)
    public void onVehicleDamage(VehicleDamageEvent event) {
        var player = playerOf(event.getAttacker());
        if (player != null)
            handleBreak(player, event.getVehicle().getLocation(), materialOf(event.getVehicle()), event);
    }

    @EventHandler(priority = EventPriority.NORMAL, ignoreCancelled = true)
    public void onVehicleDestroy(VehicleDestroyEvent event) {
        var player = playerOf(event.getAttacker());
        if (player != null)
            handleBreak(player, event.getVehicle().getLocation(), materialOf(event.getVehicle()), event);
    }

    private void handleBreak(Player player, Location location, Material material, Cancellable event) {

        if (player == null)
            return;

        if (PermissionManager.instance().hasGlobalOverrides(player))
            return;

        if (!PermissionManager.instance().checkLocationPermissions(player, location,
                PermissionType.BREAK, material)) {
            event.setCancelled(true);
            United.messenger().send(player, "general-errors.not-allowed");
        }
    }

    // Placement listeners

    @EventHandler(priority = EventPriority.NORMAL, ignoreCancelled = true)
    public void onBlockPlace(BlockPlaceEvent event) {
        handlePlace(event.getPlayer(), event.getBlock().getLocation(), event.getBlock().getType(), event);
    }

    @EventHandler(priority = EventPriority.NORMAL, ignoreCancelled = true)
    public void onItemFramePlace(PlayerItemFrameChangeEvent event) {
        if (event.getAction() == PlayerItemFrameChangeEvent.ItemFrameChangeAction.PLACE) {
            handlePlace(event.getPlayer(), event.getItemFrame().getLocation(), materialOf(event.getItemFrame()), event);
        }
    }

    @EventHandler(priority = EventPriority.NORMAL, ignoreCancelled = true)
    public void onHangingPlace(HangingPlaceEvent event) {
        handlePlace(event.getPlayer(), event.getBlock().getLocation(), materialOf(event.getEntity()), event);
    }

    @EventHandler(priority = EventPriority.NORMAL, ignoreCancelled = true)
    public void onEntityPlace(EntityPlaceEvent event) {
        if (event.getPlayer() == null)
            return;
        handlePlace(event.getPlayer(), event.getBlock().getLocation(), materialOf(event.getEntity()), event);
    }

    @EventHandler(priority = EventPriority.NORMAL, ignoreCancelled = true)
    public void onBucketEmpty(PlayerBucketEmptyEvent event) {
        handlePlace(event.getPlayer(), event.getBlock().getLocation(), event.getBucket(), event);
    }

    private void handlePlace(Player player, Location location, Material material, Cancellable event) {

        if (player == null)
            return;

        if (PermissionManager.instance().hasGlobalOverrides(player))
            return;

        if (!PermissionManager.instance().checkLocationPermissions(player, location,
                PermissionType.PLACE, material)) {

            event.setCancelled(true);
            United.messenger().send(player, "general-errors.not-allowed");
            return;
        }
    }

    // Open, interact and switch listeners

    @EventHandler(priority = EventPriority.NORMAL, ignoreCancelled = true)
    public void onBlockInteract(PlayerInteractEvent event) {

        Player player = event.getPlayer();

        if (PermissionManager.instance().hasGlobalOverrides(player))
            return;

        var block = event.getClickedBlock();
        if (block == null || block.isEmpty() || block.getType() == Material.AIR)
            return;

        if (Tag.BEDS.isTagged(block.getType())
                && PermissionManager.instance().hasPlotBehavior(block.getLocation(), PlotTypeBehavior.INN))
            return;

        var blockType = block.getType();
        if (PermissionManager.instance().isProtectedContainer(blockType)) {
            if (!PermissionManager.instance().checkLocationPermissions(player, block.getLocation(),
                    PermissionType.CONTAINER)) {
                event.setCancelled(true);
                United.messenger().send(player, "general-errors.not-allowed");
                return;
            }
        }

        if (PermissionManager.instance().isProtectedUseBlock(blockType)) {
            if (!PermissionManager.instance().checkLocationPermissions(player, block.getLocation(),
                    PermissionType.BLOCK_USE)) {
                event.setCancelled(true);
                United.messenger().send(player, "general-errors.not-allowed");
                return;
            }
        }

        if (PermissionManager.instance().isProtectedSwitch(blockType)) {
            if (!PermissionManager.instance().checkLocationPermissions(player, block.getLocation(),
                    PermissionType.SWITCH)) {
                event.setCancelled(true);
                United.messenger().send(player, "general-errors.not-allowed");
                return;
            }
        }

    }

    @EventHandler(priority = EventPriority.NORMAL, ignoreCancelled = true)
    public void onSignChange(SignChangeEvent event) {
        var player = event.getPlayer();
        if (PermissionManager.instance().hasGlobalOverrides(player))
            return;

        var block = event.getBlock();
        if (!PermissionManager.instance().isProtectedUseBlock(block.getType()))
            return;

        if (!PermissionManager.instance().checkLocationPermissions(player, block.getLocation(),
                PermissionType.BLOCK_USE)) {
            event.setCancelled(true);
            United.messenger().send(player, "general-errors.not-allowed");
        }
    }

    @EventHandler(priority = EventPriority.NORMAL, ignoreCancelled = true)
    public void onBlockIgnite(BlockIgniteEvent event) {
        var directPlayer = event.getPlayer();
        var player = directPlayer != null ? directPlayer : shooterOf(event.getIgnitingEntity());
        if (player == null || PermissionManager.instance().hasGlobalOverrides(player))
            return;

        if (!PermissionManager.instance().checkLocationPermissions(player, event.getBlock().getLocation(),
                PermissionType.PLACE, Material.FIRE)) {
            event.setCancelled(true);
            if (directPlayer != null)
                United.messenger().send(player, "general-errors.not-allowed");
        }
    }

    @EventHandler(priority = EventPriority.NORMAL, ignoreCancelled = true)
    public void onEntityInteract(PlayerInteractEntityEvent event) {
        var player = event.getPlayer();
        if (PermissionManager.instance().hasGlobalOverrides(player))
            return;

        var entity = event.getRightClicked();
        var entityType = entity.getType().toString();
        if (UnitedLandsConfig.get().protection().interact().contains(entityType)) {
            handleInteract(player, entity.getLocation(), entity.getType(), event);
        }

    }

    @EventHandler(priority = EventPriority.NORMAL, ignoreCancelled = true)
    public void onArmorStandManipulate(PlayerArmorStandManipulateEvent event) {
        var armorStand = event.getRightClicked();
        if (UnitedLandsConfig.get().protection().interact().contains(armorStand.getType().toString()))
            handleInteract(event.getPlayer(), armorStand.getLocation(), armorStand.getType(), event);
    }

    @EventHandler(priority = EventPriority.NORMAL, ignoreCancelled = true)
    public void onGrappleEntity(PlayerFishEvent event) {
        if (event.getState() == PlayerFishEvent.State.CAUGHT_ENTITY) {
            Player player = event.getPlayer();
            Entity caughtEntity = event.getCaught();

            if (caughtEntity != null) {
                handleInteract(player, caughtEntity.getLocation(), caughtEntity.getType(), event);
            }
        }
    }

    @EventHandler(priority = EventPriority.NORMAL, ignoreCancelled = true)
    public void onBonemeal(BlockFertilizeEvent event) {
        var player = event.getPlayer();
        if (player == null)
            return;
        handleInteract(player, event.getBlock().getLocation(), null, event);
    }

    private void handleInteract(Player player, Location location, EntityType entityType, Cancellable event) {

        if (player == null)
            return;

        if (PermissionManager.instance().hasGlobalOverrides(player))
            return;

        var allowed = entityType != null
                ? PermissionManager.instance().checkLocationPermissions(player, location, PermissionType.INTERACT, entityType)
                : PermissionManager.instance().checkLocationPermissions(player, location, PermissionType.INTERACT);
        if (!allowed) {
            event.setCancelled(true);
            United.messenger().send(player, "general-errors.not-allowed");
        }
    }

    // Entity and projectile listeners

    @EventHandler(priority = EventPriority.NORMAL, ignoreCancelled = true)
    public void onEntityChangeBlock(EntityChangeBlockEvent event) {
        if (event.getEntity() instanceof Player player) {
            if (PermissionManager.instance().hasGlobalOverrides(player))
                return;
            if (!PermissionManager.instance().checkLocationPermissions(player, event.getBlock().getLocation(),
                    PermissionType.BREAK)) {
                event.setCancelled(true);
                United.messenger().send(player, "general-errors.not-allowed");
            }
            return;
        }

        var player = shooterOf(event.getEntity());
        if (player == null || PermissionManager.instance().hasGlobalOverrides(player))
            return;

        var block = event.getBlock();
        if (!PermissionManager.instance().checkLocationPermissions(player, block.getLocation(),
                PermissionType.BREAK, block.getType()))
            event.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.NORMAL, ignoreCancelled = true)
    public void onProjectileInteract(EntityInteractEvent event) {
        var player = shooterOf(event.getEntity());
        if (player == null || PermissionManager.instance().hasGlobalOverrides(player))
            return;

        var block = event.getBlock();
        if (!PermissionManager.instance().isProtectedSwitch(block.getType()))
            return;

        if (!PermissionManager.instance().checkLocationPermissions(player, block.getLocation(),
                PermissionType.SWITCH))
            event.setCancelled(true);
    }

    // Helpers

    private Player shooterOf(Entity entity) {
        if (entity instanceof Projectile projectile && projectile.getShooter() instanceof Player shooter)
            return shooter;
        return null;
    }

    private Player playerOf(Entity entity) {
        if (entity instanceof Player player)
            return player;
        if (entity instanceof Projectile projectile && projectile.getShooter() instanceof Player shooter)
            return shooter;
        return null;
    }

    private Material materialOf(Entity entity) {
        return Material.matchMaterial(entity.getType().name());
    }

}
