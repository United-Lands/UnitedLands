package org.unitedlands.unitedlands.classes.events.country;

import org.unitedlands.unitedlands.classes.Country;
import org.unitedlands.unitedlands.classes.events.base.CountryEvent;

public class CountryBankruptEvent extends CountryEvent {

    public CountryBankruptEvent(Country country) {
        super(country);
    }

}
