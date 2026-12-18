package org.unitedlands.unitedlands.classes.events.settlement;

import org.unitedlands.unitedlands.classes.Settlement;
import org.unitedlands.unitedlands.classes.events.base.SettlementEvent;

public class SettlementBankruptEvent extends SettlementEvent {

    public SettlementBankruptEvent(Settlement settlement) {
        super(settlement);
    }

}
