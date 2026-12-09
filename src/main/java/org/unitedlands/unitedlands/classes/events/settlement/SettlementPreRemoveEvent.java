package org.unitedlands.unitedlands.classes.events.settlement;

import org.bukkit.command.CommandSender;
import org.bukkit.event.HandlerList;
import org.unitedlands.classes.events.UnitedLandsPreActionEvent;
import org.unitedlands.unitedlands.classes.Settlement;

public class SettlementPreRemoveEvent extends UnitedLandsPreActionEvent {

    private static final HandlerList handlers = new HandlerList();

    private final Settlement settlement;
    private final SettlementRemovalCause cause;

    public SettlementPreRemoveEvent(Settlement settlement, SettlementRemovalCause cause, CommandSender initiator) {
        super(initiator);
        this.settlement = settlement;
        this.cause = cause;
    }

    public Settlement getSettlement() {
        return settlement;
    }

    public SettlementRemovalCause getCause() {
        return cause;
    }

    @Override
    public HandlerList getHandlers() {
        return handlers;
    }

    public static HandlerList getHandlerList() {
        return handlers;
    }

}
