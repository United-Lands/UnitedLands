package org.unitedlands.unitedlands.classes.events.settlement;

import org.unitedlands.unitedlands.classes.Coordinates;
import org.unitedlands.unitedlands.classes.Settlement;
import org.unitedlands.unitedlands.classes.events.base.SettlementEvent;


public class SettlementPreClaimEvent extends SettlementEvent {

    private final Coordinates chunkCoordinates;
    private String cancelMessage;

    public SettlementPreClaimEvent(Settlement settlement, Coordinates chunkCoordinates) {
        super(settlement);
        this.chunkCoordinates = chunkCoordinates;
    }

    public Coordinates getChunkCoordinates() {
        return chunkCoordinates;
    }

    public String getCancelMessage() {
        return cancelMessage;
    }

    public void setCancelMessage(String cancelMessage) {
        this.cancelMessage = cancelMessage;
    }



}
