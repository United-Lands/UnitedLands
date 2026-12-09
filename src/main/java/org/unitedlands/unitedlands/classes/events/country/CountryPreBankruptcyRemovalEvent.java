package org.unitedlands.unitedlands.classes.events.country;

import org.bukkit.event.HandlerList;
import org.unitedlands.classes.events.UnitedLandsPreActionEvent;
import org.unitedlands.unitedlands.classes.Country;

public class CountryPreBankruptcyRemovalEvent extends UnitedLandsPreActionEvent {

    private static final HandlerList handlers = new HandlerList();

    private final Country country;

    public CountryPreBankruptcyRemovalEvent(Country country) {
        super(null);
        this.country = country;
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
