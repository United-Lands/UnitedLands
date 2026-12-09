package org.unitedlands.unitedlands.classes.events.settlement;

import org.bukkit.entity.Player;
import org.bukkit.event.HandlerList;
import org.unitedlands.unitedlands.classes.Settlement;
import org.unitedlands.unitedlands.classes.SettlementChunk;
import org.unitedlands.unitedlands.classes.events.base.SettlementPlayerEvent;

public class SettlementKeepInventoryEvent extends SettlementPlayerEvent {

    private static final HandlerList handlers = new HandlerList();

    private final SettlementChunk settlementChunk;

    public SettlementKeepInventoryEvent(Settlement settlement, SettlementChunk settlementChunk, Player player) {
        super(settlement, player);
        this.settlementChunk = settlementChunk;
    }

    public SettlementChunk getSettlementChunk() {
        return settlementChunk;
    }

    @Override
    public HandlerList getHandlers() {
        return handlers;
    }

    public static HandlerList getHandlerList() {
        return handlers;
    }

}
