package org.unitedlands.unitedlands.classes.events.country;

import org.bukkit.command.CommandSender;
import org.bukkit.event.HandlerList;
import org.unitedlands.classes.events.UnitedLandsPreActionEvent;
import org.unitedlands.unitedlands.classes.Country;

public class CountryPreMergeEvent extends UnitedLandsPreActionEvent {

    private static final HandlerList handlers = new HandlerList();

    private final Country prevailing;
    private final Country country;

    public CountryPreMergeEvent(Country prevailing, Country merging, CommandSender initiator) {
        super(initiator);
        this.prevailing = prevailing;
        this.country = merging;
    }

    public Country getCountry() {
        return country;
    }

    public Country getPrevailing() {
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
