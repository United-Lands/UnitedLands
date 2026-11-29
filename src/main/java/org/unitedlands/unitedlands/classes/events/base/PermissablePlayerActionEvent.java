package org.unitedlands.unitedlands.classes.events.base;

import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.Nullable;
import org.unitedlands.unitedlands.classes.PermissionType;

public class PermissablePlayerActionEvent extends PlayerEvent {

    private final Location location;
    private final PermissionType permissionType;
    private final Material material;
    private final EntityType entityType;

    public PermissablePlayerActionEvent(Player player, Location location, PermissionType permissionType) {
        this(player, location, permissionType, null, null);
    }

    public PermissablePlayerActionEvent(Player player, Location location, PermissionType permissionType,
            @Nullable Material material, @Nullable EntityType entityType) {
        super(player);
        this.location = location;
        this.permissionType = permissionType;
        this.material = material;
        this.entityType = entityType;
    }

    public Location getLocation() {
        return location;
    }

    public PermissionType getPermissionType() {
        return permissionType;
    }

    public @Nullable Material getMaterial() {
        return material;
    }

    public @Nullable EntityType getEntityType() {
        return entityType;
    }

}
