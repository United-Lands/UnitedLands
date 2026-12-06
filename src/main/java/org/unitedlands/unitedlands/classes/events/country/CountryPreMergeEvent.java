package org.unitedlands.unitedlands.classes.events.country;

import org.unitedlands.unitedlands.classes.Country;
import org.unitedlands.unitedlands.classes.events.base.CountryEvent;

public class CountryPreMergeEvent extends CountryEvent {

    private final Country prevailing;
    private String cancelMessage;

    public CountryPreMergeEvent(Country prevailing, Country merging) {
        super(merging);
        this.prevailing = prevailing;
    }

    public Country getPrevailing() {
        return prevailing;
    }

    public String getCancelMessage() {
        return cancelMessage;
    }

    public void setCancelMessage(String cancelMessage) {
        this.cancelMessage = cancelMessage;
    }

}
