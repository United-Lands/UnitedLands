package org.unitedlands.unitedlands.classes.events.settlement;

import org.bukkit.command.CommandSender;
import org.bukkit.event.HandlerList;
import org.unitedlands.classes.events.UnitedLandsPreActionEvent;
import org.unitedlands.unitedlands.classes.Country;
import org.unitedlands.unitedlands.classes.Settlement;

public class SettlementPreJoinCountryEvent extends UnitedLandsPreActionEvent {

    private static final HandlerList handlers = new HandlerList();

    private final Settlement settlement;
    private final Country country;

    public SettlementPreJoinCountryEvent(Settlement settlement, Country country, CommandSender initiator) {
        super(initiator);
        this.settlement = settlement;
        this.country = country;
    }

    public Settlement getSettlement() {
        return settlement;
    }

    public Country getCountry() {
        return country;
    }

    @Override
    public HandlerList getHandlers() {
        return handlers;
    }

    public static HandlerList getHandlerList() {
        return handlers;
    }

}
