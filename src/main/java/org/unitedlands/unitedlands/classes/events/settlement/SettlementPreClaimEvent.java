package org.unitedlands.unitedlands.classes.events.settlement;

import org.bukkit.command.CommandSender;
import org.bukkit.event.HandlerList;
import org.unitedlands.classes.events.UnitedLandsPreActionEvent;
import org.unitedlands.unitedlands.classes.Coordinates;
import org.unitedlands.unitedlands.classes.Settlement;

public class SettlementPreClaimEvent extends UnitedLandsPreActionEvent {

    private static final HandlerList handlers = new HandlerList();

    private final Settlement settlement;
    private final Coordinates chunkCoordinates;

    public SettlementPreClaimEvent(Settlement settlement, Coordinates chunkCoordinates, CommandSender initiator) {
        super(initiator);
        this.settlement = settlement;
        this.chunkCoordinates = chunkCoordinates;
    }

    public Settlement getSettlement() {
        return settlement;
    }

    public Coordinates getChunkCoordinates() {
        return chunkCoordinates;
    }

    @Override
    public HandlerList getHandlers() {
        return handlers;
    }

    public static HandlerList getHandlerList() {
        return handlers;
    }

}
