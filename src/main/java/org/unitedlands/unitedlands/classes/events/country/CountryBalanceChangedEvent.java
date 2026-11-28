package org.unitedlands.unitedlands.classes.events.country;

import org.unitedlands.unitedlands.classes.Country;
import org.unitedlands.unitedlands.classes.events.base.CountryEvent;

public class CountryBalanceChangedEvent extends CountryEvent {

    public CountryBalanceChangedEvent(Country country) {
        super(country);
    }

}
