package org.unitedlands.unitedlands.classes.events.settlement;

import org.bukkit.command.CommandSender;
import org.bukkit.event.HandlerList;
import org.unitedlands.classes.events.UnitedLandsPreActionEvent;
import org.unitedlands.unitedlands.classes.Country;
import org.unitedlands.unitedlands.classes.Settlement;

public class SettlementPreLeaveCountryEvent extends UnitedLandsPreActionEvent {

    private static final HandlerList handlers = new HandlerList();

    private final Settlement settlement;
    private final Country country;
    private final SettlementCountryLeaveCause cause;

    public SettlementPreLeaveCountryEvent(Settlement settlement, Country country, SettlementCountryLeaveCause cause, CommandSender initiator) {
        super(initiator);
        this.settlement = settlement;
        this.country = country;
        this.cause = cause;
    }

    public Settlement getSettlement() {
        return settlement;
    }

    public Country getCountry() {
        return country;
    }

    public SettlementCountryLeaveCause getCause() {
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
