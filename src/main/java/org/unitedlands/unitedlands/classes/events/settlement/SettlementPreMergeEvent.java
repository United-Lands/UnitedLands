package org.unitedlands.unitedlands.classes.events.settlement;

import org.unitedlands.unitedlands.classes.Settlement;
import org.unitedlands.unitedlands.classes.events.base.SettlementEvent;

public class SettlementPreMergeEvent extends SettlementEvent {

    private final Settlement prevailing;
    private String cancelMessage;

    public SettlementPreMergeEvent(Settlement prevailing, Settlement merging) {
        super(merging);
        this.prevailing = prevailing;
    }

    public Settlement getPrevailing() {
        return prevailing;
    }

    public String getCancelMessage() {
        return cancelMessage;
    }

    public void setCancelMessage(String cancelMessage) {
        this.cancelMessage = cancelMessage;
    }

}
