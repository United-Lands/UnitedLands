package org.unitedlands.unitedlands.classes.events.country;

import org.bukkit.command.CommandSender;
import org.bukkit.event.HandlerList;
import org.unitedlands.classes.events.UnitedLandsPreActionEvent;
import org.unitedlands.unitedlands.classes.Country;
import org.unitedlands.unitedlands.classes.Settlement;

public class CountryPreCapitalChangeEvent extends UnitedLandsPreActionEvent {

    private static final HandlerList handlers = new HandlerList();

    private final Country country;
    private final Settlement previousCapital;
    private final Settlement newCapital;

    public CountryPreCapitalChangeEvent(Country country, Settlement previousCapital, Settlement newCapital, CommandSender initiator) {
        super(initiator);
        this.country = country;
        this.previousCapital = previousCapital;
        this.newCapital = newCapital;
    }

    public Country getCountry() {
        return country;
    }

    public Settlement getPreviousCapital() {
        return previousCapital;
    }

    public Settlement getNewCapital() {
        return newCapital;
    }

    @Override
    public HandlerList getHandlers() {
        return handlers;
    }

    public static HandlerList getHandlerList() {
        return handlers;
    }

}
