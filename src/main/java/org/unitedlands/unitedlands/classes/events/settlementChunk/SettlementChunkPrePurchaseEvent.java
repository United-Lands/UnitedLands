package org.unitedlands.unitedlands.classes.events.settlementchunk;

import org.bukkit.command.CommandSender;
import org.bukkit.event.HandlerList;
import org.unitedlands.classes.events.UnitedLandsPreActionEvent;
import org.unitedlands.unitedlands.classes.Citizen;
import org.unitedlands.unitedlands.classes.Settlement;
import org.unitedlands.unitedlands.classes.SettlementChunk;

public class SettlementChunkPrePurchaseEvent extends UnitedLandsPreActionEvent {

    private static final HandlerList handlers = new HandlerList();

    private final Settlement settlement;
    private final SettlementChunk settlementChunk;
    private final Citizen buyer;

    public SettlementChunkPrePurchaseEvent(Settlement settlement, SettlementChunk settlementChunk, Citizen buyer, CommandSender initiator) {
        super(initiator);
        this.settlement = settlement;
        this.settlementChunk = settlementChunk;
        this.buyer = buyer;
    }

    public Settlement getSettlement() {
        return settlement;
    }

    public SettlementChunk getSettlementChunk() {
        return settlementChunk;
    }

    public Citizen getBuyer() {
        return buyer;
    }

    @Override
    public HandlerList getHandlers() {
        return handlers;
    }

    public static HandlerList getHandlerList() {
        return handlers;
    }

}
