package org.unitedlands.unitedlands.classes.events.settlement;

import org.bukkit.command.CommandSender;
import org.bukkit.event.HandlerList;
import org.unitedlands.classes.events.UnitedLandsPreActionEvent;
import org.unitedlands.unitedlands.classes.Citizen;
import org.unitedlands.unitedlands.classes.Settlement;
import org.unitedlands.unitedlands.classes.events.RankChangeType;

public class SettlementPreRankChangeEvent extends UnitedLandsPreActionEvent {

    private static final HandlerList handlers = new HandlerList();

    private final Settlement settlement;
    private final Citizen citizen;
    private final String rank;
    private final RankChangeType changeType;

    public SettlementPreRankChangeEvent(Settlement settlement, Citizen citizen, String rank, RankChangeType changeType, CommandSender initiator) {
        super(initiator);
        this.settlement = settlement;
        this.citizen = citizen;
        this.rank = rank;
        this.changeType = changeType;
    }

    public Settlement getSettlement() {
        return settlement;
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
