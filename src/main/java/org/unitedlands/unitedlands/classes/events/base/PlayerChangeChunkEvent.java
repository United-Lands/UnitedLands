package org.unitedlands.unitedlands.classes.events.base;

import org.bukkit.Chunk;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.unitedlands.unitedlands.classes.Coordinates;
import org.unitedlands.unitedlands.utils.CoordinateUtils;

public class PlayerChangeChunkEvent extends PlayerEvent {

    private Chunk fromChunk;
    private Location fromLocation;
    private Coordinates fromCoordinates;

    private Chunk toChunk;
    private Location toLocation;
    private Coordinates toCoordinates;

    public PlayerChangeChunkEvent(Player player, Location fromLocation, Location toLocation) {
        this(player, fromLocation, toLocation,
                fromLocation != null ? CoordinateUtils.locationToChunkCoordinates(fromLocation) : null,
                toLocation != null ? CoordinateUtils.locationToChunkCoordinates(toLocation) : null);
    }

    public PlayerChangeChunkEvent(Player player, Location fromLocation, Location toLocation, Coordinates fromCoordinateds,
            Coordinates toCoordinates) {
        super(player);
        this.fromLocation = fromLocation;
        this.fromChunk = fromLocation != null ? fromLocation.getChunk() : null;
        this.fromCoordinates = fromCoordinateds;
        this.toLocation = toLocation;
        this.toChunk = toLocation != null ? toLocation.getChunk() : null;
        this.toCoordinates = toCoordinates;
    }

    public Chunk getFromChunk() {
        return fromChunk;
    }

    public Location getFromLocation() {
        return fromLocation;
    }

    public Chunk getToChunk() {
        return toChunk;
    }

    public Location getToLocation() {
        return toLocation;
    }

    public Coordinates getFromCoordinates() {
        return fromCoordinates;
    }

    public Coordinates getToCoordinates() {
        return toCoordinates;
    }

}
