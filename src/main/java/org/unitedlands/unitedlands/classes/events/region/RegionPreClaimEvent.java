package org.unitedlands.unitedlands.classes.events.region;

import org.bukkit.command.CommandSender;
import org.bukkit.event.HandlerList;
import org.unitedlands.classes.events.UnitedLandsPreActionEvent;
import org.unitedlands.unitedlands.classes.Country;
import org.unitedlands.unitedlands.classes.Region;

public class RegionPreClaimEvent extends UnitedLandsPreActionEvent {

    private static final HandlerList handlers = new HandlerList();

    private final Region region;
    private final Country country;
    private final boolean doubleClaim;

    public RegionPreClaimEvent(Region region, Country country, boolean doubleClaim, CommandSender initiator) {
        super(initiator);
        this.region = region;
        this.country = country;
        this.doubleClaim = doubleClaim;
    }

    public Region getRegion() {
        return region;
    }

    public Country getCountry() {
        return country;
    }

    public boolean isDoubleClaim() {
        return doubleClaim;
    }

    @Override
    public HandlerList getHandlers() {
        return handlers;
    }

    public static HandlerList getHandlerList() {
        return handlers;
    }

}
