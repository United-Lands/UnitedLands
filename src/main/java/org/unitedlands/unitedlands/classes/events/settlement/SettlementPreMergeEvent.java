package org.unitedlands.unitedlands.classes.events.settlement;

import org.bukkit.command.CommandSender;
import org.bukkit.event.HandlerList;
import org.unitedlands.classes.events.UnitedLandsPreActionEvent;
import org.unitedlands.unitedlands.classes.Settlement;

public class SettlementPreMergeEvent extends UnitedLandsPreActionEvent {

    private static final HandlerList handlers = new HandlerList();

    private final Settlement prevailing;
    private final Settlement settlement;

    public SettlementPreMergeEvent(Settlement prevailing, Settlement merging, CommandSender initiator) {
        super(initiator);
        this.prevailing = prevailing;
        this.settlement = merging;
    }

    public Settlement getSettlement() {
        return settlement;
    }

    public Settlement getPrevailing() {
        return prevailing;
    }

    @Override
    public HandlerList getHandlers() {
        return handlers;
    }

    public static HandlerList getHandlerList() {
        return handlers;
    }

}
