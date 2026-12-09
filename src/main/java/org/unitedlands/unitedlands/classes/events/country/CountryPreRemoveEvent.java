package org.unitedlands.unitedlands.classes.events.country;

import org.bukkit.command.CommandSender;
import org.bukkit.event.HandlerList;
import org.unitedlands.classes.events.UnitedLandsPreActionEvent;
import org.unitedlands.unitedlands.classes.Country;

public class CountryPreRemoveEvent extends UnitedLandsPreActionEvent {

    private static final HandlerList handlers = new HandlerList();

    private final Country country;
    private final CountryRemovalCause cause;

    public CountryPreRemoveEvent(Country country, CountryRemovalCause cause, CommandSender initiator) {
        super(initiator);
        this.country = country;
        this.cause = cause;
    }

    public Country getCountry() {
        return country;
    }

    public CountryRemovalCause getCause() {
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
