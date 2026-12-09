package org.unitedlands.unitedlands.classes.events.settlement;

import org.bukkit.event.HandlerList;
import org.unitedlands.classes.events.UnitedLandsPreActionEvent;
import org.unitedlands.unitedlands.classes.Settlement;

public class SettlementPreBankruptcyRemovalEvent extends UnitedLandsPreActionEvent {

    private static final HandlerList handlers = new HandlerList();

    private final Settlement settlement;

    public SettlementPreBankruptcyRemovalEvent(Settlement settlement) {
        super(null);
        this.settlement = settlement;
    }

    public Settlement getSettlement() {
        return settlement;
    }

    @Override
    public HandlerList getHandlers() {
        return handlers;
    }

    public static HandlerList getHandlerList() {
        return handlers;
    }

}
