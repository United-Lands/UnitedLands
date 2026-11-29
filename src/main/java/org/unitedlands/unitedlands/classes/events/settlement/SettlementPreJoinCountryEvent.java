package org.unitedlands.unitedlands.classes.events.settlement;

import org.unitedlands.unitedlands.classes.Country;
import org.unitedlands.unitedlands.classes.Settlement;
import org.unitedlands.unitedlands.classes.events.base.SettlementEvent;

public class SettlementPreJoinCountryEvent extends SettlementEvent {

    private final Country country;
    private String cancelMessage;

    public SettlementPreJoinCountryEvent(Settlement settlement, Country country) {
        super(settlement);
        this.country = country;
    }

    public Country getCountry() {
        return country;
    }

    public String getCancelMessage() {
        return cancelMessage;
    }

    public void setCancelMessage(String cancelMessage) {
        this.cancelMessage = cancelMessage;
    }

}
