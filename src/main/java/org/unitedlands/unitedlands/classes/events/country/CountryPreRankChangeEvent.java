package org.unitedlands.unitedlands.classes.events.country;

import org.bukkit.command.CommandSender;
import org.bukkit.event.HandlerList;
import org.unitedlands.classes.events.UnitedLandsPreActionEvent;
import org.unitedlands.unitedlands.classes.Citizen;
import org.unitedlands.unitedlands.classes.Country;
import org.unitedlands.unitedlands.classes.events.RankChangeType;

public class CountryPreRankChangeEvent extends UnitedLandsPreActionEvent {

    private static final HandlerList handlers = new HandlerList();

    private final Country country;
    private final Citizen citizen;
    private final String rank;
    private final RankChangeType changeType;

    public CountryPreRankChangeEvent(Country country, Citizen citizen, String rank, RankChangeType changeType, CommandSender initiator) {
        super(initiator);
        this.country = country;
        this.citizen = citizen;
        this.rank = rank;
        this.changeType = changeType;
    }

    public Country getCountry() {
        return country;
    }

    public Citizen getCitizen() {
        return citizen;
    }

    public String getRank() {
        return rank;
    }

    public RankChangeType getChangeType() {
        return changeType;
    }

    @Override
    public HandlerList getHandlers() {
        return handlers;
    }

    public static HandlerList getHandlerList() {
        return handlers;
    }

}
