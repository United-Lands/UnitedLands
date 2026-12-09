package org.unitedlands.unitedlands.classes.events.region;

import org.bukkit.command.CommandSender;
import org.bukkit.event.HandlerList;
import org.unitedlands.classes.events.UnitedLandsPreActionEvent;
import org.unitedlands.unitedlands.classes.Citizen;
import org.unitedlands.unitedlands.classes.Region;

public class RegionPreAdministratorChangeEvent extends UnitedLandsPreActionEvent {

    private static final HandlerList handlers = new HandlerList();

    private final Region region;
    private final Citizen previousAdministrator;
    private final Citizen newAdministrator;

    public RegionPreAdministratorChangeEvent(Region region, Citizen previousAdministrator, Citizen newAdministrator, CommandSender initiator) {
        super(initiator);
        this.region = region;
        this.previousAdministrator = previousAdministrator;
        this.newAdministrator = newAdministrator;
    }

    public Region getRegion() {
        return region;
    }

    public Citizen getPreviousAdministrator() {
        return previousAdministrator;
    }

    public Citizen getNewAdministrator() {
        return newAdministrator;
    }

    @Override
    public HandlerList getHandlers() {
        return handlers;
    }

    public static HandlerList getHandlerList() {
        return handlers;
    }

}
