package org.unitedlands.unitedlands.classes.events.settlement;

import org.unitedlands.unitedlands.classes.Settlement;
import org.unitedlands.unitedlands.classes.events.base.SettlementEvent;

public class SettlementRemovedEvent extends SettlementEvent {

    private final SettlementRemovalCause cause;

    public SettlementRemovedEvent(Settlement settlement, SettlementRemovalCause cause) {
        super(settlement);
        this.cause = cause;
    }

    public SettlementRemovalCause getCause() {
        return cause;
    }

}
