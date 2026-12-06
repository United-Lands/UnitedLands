package org.unitedlands.unitedlands.classes.events.settlement;

import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.event.Cancellable;
import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;
import org.unitedlands.unitedlands.classes.Coordinates;

public class SettlementPreCreateEvent extends Event implements Cancellable {

    private static final HandlerList handlers = new HandlerList();
    private boolean cancelled;
    private String cancelMessage;

    private final Player player;
    private final String name;
    private final Coordinates chunkCoordinates;
    private final Location spawn;

    public SettlementPreCreateEvent(Player player, String name, Coordinates chunkCoordinates, Location spawn) {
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

    public String getCancelMessage() {
        return cancelMessage;
    }

    public void setCancelMessage(String cancelMessage) {
        this.cancelMessage = cancelMessage;
    }

    @Override
    public HandlerList getHandlers() {
        return handlers;
    }

    public static HandlerList getHandlerList() {
        return handlers;
    }

    @Override
    public boolean isCancelled() {
        return cancelled;
    }

    @Override
    public void setCancelled(boolean cancelled) {
        this.cancelled = cancelled;
    }

}
