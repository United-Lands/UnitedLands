package org.unitedlands.unitedlands.classes.events.settlement;

import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.event.HandlerList;
import org.unitedlands.classes.events.UnitedLandsPreActionEvent;
import org.unitedlands.unitedlands.classes.Coordinates;

public class SettlementPreCreateEvent extends UnitedLandsPreActionEvent {

    private static final HandlerList handlers = new HandlerList();

    private final Player player;
    private final String name;
    private final Coordinates chunkCoordinates;
    private final Location spawn;

    public SettlementPreCreateEvent(Player player, String name, Coordinates chunkCoordinates, Location spawn) {
        super(player);
        this.player = player;
        this.name = name;
        this.chunkCoordinates = chunkCoordinates;
        this.spawn = spawn;
    }

    public Player getPlayer() {
        return player;
    }

    public String getName() {
        return name;
    }

    public Coordinates getChunkCoordinates() {
        return chunkCoordinates;
    }

    public Location getSpawn() {
        return spawn;
    }

    @Override
    public HandlerList getHandlers() {
        return handlers;
    }

    public static HandlerList getHandlerList() {
        return handlers;
    }

}
