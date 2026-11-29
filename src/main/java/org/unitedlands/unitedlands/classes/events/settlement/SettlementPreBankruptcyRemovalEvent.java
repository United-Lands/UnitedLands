package org.unitedlands.unitedlands.classes.events.settlement;

import org.unitedlands.unitedlands.classes.Settlement;
import org.unitedlands.unitedlands.classes.events.base.SettlementEvent;

public class SettlementPreBankruptcyRemovalEvent extends SettlementEvent {

    public SettlementPreBankruptcyRemovalEvent(Settlement settlement) {
        super(settlement);
    }

}
