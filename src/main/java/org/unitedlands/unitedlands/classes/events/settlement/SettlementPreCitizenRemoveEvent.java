package org.unitedlands.unitedlands.classes.events.settlement;

import org.bukkit.command.CommandSender;
import org.bukkit.event.HandlerList;
import org.unitedlands.classes.events.UnitedLandsPreActionEvent;
import org.unitedlands.unitedlands.classes.Citizen;
import org.unitedlands.unitedlands.classes.Settlement;

public class SettlementPreCitizenRemoveEvent extends UnitedLandsPreActionEvent {

    private static final HandlerList handlers = new HandlerList();

    private final Settlement settlement;
    private final Citizen citizen;
    private final SettlementCitizenRemovalCause cause;

    public SettlementPreCitizenRemoveEvent(Settlement settlement, Citizen citizen, SettlementCitizenRemovalCause cause, CommandSender initiator) {
        super(initiator);
        this.settlement = settlement;
        this.citizen = citizen;
        this.cause = cause;
    }

    public Settlement getSettlement() {
        return settlement;
    }

    public Citizen getCitizen() {
        return citizen;
    }

    public SettlementCitizenRemovalCause getCause() {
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
