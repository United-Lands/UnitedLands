package org.unitedlands.unitedlands.classes.events.settlement;

import org.unitedlands.unitedlands.classes.Settlement;
import org.unitedlands.unitedlands.classes.events.base.SettlementEvent;

public class SettlementBalanceChangedEvent extends SettlementEvent {

    public SettlementBalanceChangedEvent(Settlement settlement) {
        super(settlement);
    }

}
