package org.unitedlands.unitedlands.classes.events.settlement;

import org.unitedlands.unitedlands.classes.Settlement;
import org.unitedlands.unitedlands.classes.events.base.SettlementEvent;

public class SettlementMergedEvent extends SettlementEvent {

    private final Settlement merged;

    public SettlementMergedEvent(Settlement prevailing, Settlement merged) {
        super(prevailing);
        this.merged = merged;
    }

    public Settlement getMerged() {
        return merged;
    }

}
