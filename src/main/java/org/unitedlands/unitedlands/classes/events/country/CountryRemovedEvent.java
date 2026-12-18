package org.unitedlands.unitedlands.classes.events.country;

import org.unitedlands.unitedlands.classes.Country;
import org.unitedlands.unitedlands.classes.events.base.CountryEvent;

public class CountryRemovedEvent extends CountryEvent {

    private final CountryRemovalCause cause;

    public CountryRemovedEvent(Country country, CountryRemovalCause cause) {
        super(country);
        this.cause = cause;
    }

    public CountryRemovalCause getCause() {
        return cause;
    }

}
