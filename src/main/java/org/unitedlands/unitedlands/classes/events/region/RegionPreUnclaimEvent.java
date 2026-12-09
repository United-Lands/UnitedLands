package org.unitedlands.unitedlands.classes.events.region;

import org.bukkit.command.CommandSender;
import org.bukkit.event.HandlerList;
import org.unitedlands.classes.events.UnitedLandsPreActionEvent;
import org.unitedlands.unitedlands.classes.Country;
import org.unitedlands.unitedlands.classes.Region;

public class RegionPreUnclaimEvent extends UnitedLandsPreActionEvent {

    private static final HandlerList handlers = new HandlerList();

    private final Region region;
    private final Country country;

    public RegionPreUnclaimEvent(Region region, Country country, CommandSender initiator) {
        super(initiator);
        this.region = region;
        this.country = country;
    }

    public Region getRegion() {
        return region;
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
