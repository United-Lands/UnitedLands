package org.unitedlands.unitedlands.classes.events.settlement;

import org.bukkit.command.CommandSender;
import org.bukkit.event.HandlerList;
import org.unitedlands.classes.events.UnitedLandsPreActionEvent;
import org.unitedlands.unitedlands.classes.Settlement;
import org.unitedlands.unitedlands.classes.SettlementChunk;

public class SettlementPreUnclaimEvent extends UnitedLandsPreActionEvent {

    private static final HandlerList handlers = new HandlerList();

    private final Settlement settlement;
    private final SettlementChunk settlementChunk;

    public SettlementPreUnclaimEvent(Settlement settlement, SettlementChunk settlementChunk, CommandSender initiator) {
        super(initiator);
        this.settlement = settlement;
        this.settlementChunk = settlementChunk;
    }

    public Settlement getSettlement() {
        return settlement;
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
