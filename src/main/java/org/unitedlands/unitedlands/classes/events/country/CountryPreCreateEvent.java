package org.unitedlands.unitedlands.classes.events.country;

import org.bukkit.command.CommandSender;
import org.bukkit.event.HandlerList;
import org.unitedlands.classes.events.UnitedLandsPreActionEvent;
import org.unitedlands.unitedlands.classes.Citizen;
import org.unitedlands.unitedlands.classes.Region;
import org.unitedlands.unitedlands.classes.Settlement;

public class CountryPreCreateEvent extends UnitedLandsPreActionEvent {

    private static final HandlerList handlers = new HandlerList();

    private final String name;
    private final Region region;
    private final Settlement capital;
    private final Citizen leader;

    public CountryPreCreateEvent(String name, Region region, Settlement capital, Citizen leader, CommandSender initiator) {
        super(initiator);
        this.name = name;
        this.region = region;
        this.capital = capital;
        this.leader = leader;
    }

    public String getName() {
        return name;
    }

    public Region getRegion() {
        return region;
    }

    public Settlement getCapital() {
        return capital;
    }

    public Citizen getLeader() {
        return leader;
    }

    @Override
    public HandlerList getHandlers() {
        return handlers;
    }

    public static HandlerList getHandlerList() {
        return handlers;
    }

}
