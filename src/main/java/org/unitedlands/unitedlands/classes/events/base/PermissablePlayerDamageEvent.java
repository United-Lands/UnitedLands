package org.unitedlands.unitedlands.classes.events.base;

import org.bukkit.Location;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;

public class PermissablePlayerDamageEvent extends PlayerEvent {

    public static enum DamageType {
        PVP, PVE
    }

    private final Entity target;
    private final Location location;
    private final DamageType damageType;

    public PermissablePlayerDamageEvent(Player player, Entity target, Location location, DamageType damageType) {
        super(player);
        this.target = target;
        this.location = location;
        this.damageType = damageType;
    }

    public Entity getTarget() {
        return target;
    }

    public Location getLocation() {
        return location;
    }

    public DamageType getDamageType() {
        return damageType;
    }

}
