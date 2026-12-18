package org.unitedlands.unitedlands.listeners;

import java.util.ArrayList;
import java.util.Collection;

import org.bukkit.Location;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Monster;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.entity.Tameable;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.AreaEffectCloudApplyEvent;
import org.bukkit.event.entity.EntityCombustByEntityEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.PotionSplashEvent;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.unitedlands.annotations.UnitedListener;
import org.unitedlands.unitedlands.classes.PermissionType;
import org.unitedlands.unitedlands.classes.events.base.PermissablePlayerDamageEvent;
import org.unitedlands.unitedlands.classes.events.base.PermissablePlayerDamageEvent.DamageType;

import org.unitedlands.unitedlands.managers.PermissionManager;
import org.unitedlands.unitedlands.managers.UnitedLandsDataManager;
import org.unitedlands.unitedlands.utils.CoordinateUtils;
import org.unitedlands.utils.United;

@UnitedListener
public class BukkitPlayerDamageListener implements Listener {

    @EventHandler
    private void onPlayerDamageByPlayer(EntityDamageByEntityEvent event) {

        if (event.getDamager() == null)
            return;

        Player attacker = getPlayerAttacker(event.getDamager());

        if (attacker == null) {
            if (event.getEntity() instanceof Player victim)
                handlePetAttack(event, victim);
            return;
        }

        if (event.getEntity() instanceof Player victim) {
            if (!isPvpAllowed(attacker, victim)) {
                United.messenger().send(attacker, "general-errors.damage-disabled");
                event.setCancelled(true);
            }
        } else {
            if (event.getEntity() instanceof LivingEntity livingEntity) {
                handlePveAttack(event, livingEntity, attacker);
            }
        }

    }

    @EventHandler(ignoreCancelled = true)
    private void onPotionSplash(PotionSplashEvent event) {

        if (!(event.getPotion().getShooter() instanceof Player attacker))
            return;
        if (!hasHarmfulEffect(event.getPotion().getEffects()))
            return;

        boolean blocked = false;
        for (var entity : event.getAffectedEntities()) {
            if (!isPotionTargetAllowed(attacker, entity)) {
                event.setIntensity(entity, 0);
                blocked = true;
            }
        }

        if (blocked)
            United.messenger().send(attacker, "general-errors.damage-disabled");
    }

    @EventHandler(ignoreCancelled = true)
    private void onAreaEffectCloudApply(AreaEffectCloudApplyEvent event) {

        var cloud = event.getEntity();
        if (!(cloud.getSource() instanceof Player attacker))
            return;

        var effects = new ArrayList<PotionEffect>(cloud.getCustomEffects());
        if (cloud.getBasePotionType() != null)
            effects.addAll(cloud.getBasePotionType().getPotionEffects());
        if (!hasHarmfulEffect(effects))
            return;

        event.getAffectedEntities().removeIf(entity -> !isPotionTargetAllowed(attacker, entity));
    }

    private boolean isPotionTargetAllowed(Player attacker, LivingEntity target) {
        if (target instanceof Player victim)
            return isPvpAllowed(attacker, victim);
        return isPveAllowed(attacker, target);
    }

    @EventHandler(ignoreCancelled = true)
    private void onCombustByEntity(EntityCombustByEntityEvent event) {

        if (!(event.getEntity() instanceof Player victim))
            return;

        var attacker = getPlayerAttacker(event.getCombuster());
        if (attacker != null && !isPvpAllowed(attacker, victim))
            event.setCancelled(true);
    }

    private Player getPlayerAttacker(Entity damager) {
        if (damager instanceof Player player)
            return player;
        if (damager instanceof Projectile projectile && projectile.getShooter() instanceof Player shooter)
            return shooter;
        return null;
    }

    private void handlePetAttack(EntityDamageByEntityEvent event, Player victim) {

        if (!(event.getDamager() instanceof Tameable pet) || !pet.isTamed())
            return;
        if (!isPvpBlockedAt(victim.getLocation()))
            return;

        if (pet.getOwner() instanceof Player owner && owner.isOnline()) {
            if (!isPvpAllowed(owner, victim))
                event.setCancelled(true);
        } else {
            event.setCancelled(true);
        }
    }

    private boolean isPvpAllowed(Player attacker, Player victim) {
        if (attacker.equals(victim))
            return true;
        if (!isPvpBlockedAt(victim.getLocation()))
            return true;
        return isDamagePermitted(attacker, victim, DamageType.PVP);
    }

    private boolean isPvpBlockedAt(Location location) {
        var settlementChunk = UnitedLandsDataManager.instance().getSettlementChunk(CoordinateUtils.locationToChunkCoordinates(location));
        if (settlementChunk != null)
            return !settlementChunk.allowPvp();

        var region = UnitedLandsDataManager.instance().getRegion(CoordinateUtils.locationToChunkCenterCoordinates(location));
        return region != null && !region.allowPvp();
    }

    private boolean hasHarmfulEffect(Collection<PotionEffect> effects) {
        return effects.stream().anyMatch(effect -> effect.getType().getEffectCategory() == PotionEffectType.Category.HARMFUL);
    }

    private void handlePveAttack(EntityDamageByEntityEvent event, LivingEntity victim, Player attacker) {
        if (!isPveAllowed(attacker, victim)) {
            United.messenger().send(attacker, "general-errors.damage-disabled");
            event.setCancelled(true);
        }
    }

    private boolean isPveAllowed(Player attacker, LivingEntity victim) {

        // Hostile mobs are never protected
        if (victim instanceof Monster)
            return true;

        var location = victim.getLocation();
        var settlementChunk = UnitedLandsDataManager.instance()
                .getSettlementChunk(CoordinateUtils.locationToChunkCoordinates(location));
        if (settlementChunk != null) {
            if (PermissionManager.instance().checkLocationPermissions(attacker, location,
                    PermissionType.INTERACT, victim.getType()))
                return true;
            return isDamagePermitted(attacker, victim, DamageType.PVE);
        }

        var region = UnitedLandsDataManager.instance()
                .getRegion(CoordinateUtils.locationToChunkCenterCoordinates(location));
        if (region != null && !region.allowPvp()) {
            if (!PermissionManager.instance().checkLocationPermissions(attacker, location,
                    PermissionType.INTERACT))
                return isDamagePermitted(attacker, victim, DamageType.PVE);
        }
        return true;
    }

    private boolean isDamagePermitted(Player attacker, Entity target, DamageType type) {

        // Call event. Other plugins might override the cancellation (e.g. UnitedWars in
        // war zones).
        PermissablePlayerDamageEvent damageEvent = new PermissablePlayerDamageEvent(attacker, target, target.getLocation(), type);
        damageEvent.setCancelled(true);
        damageEvent.callEvent();

        return !damageEvent.isCancelled();
    }

}
