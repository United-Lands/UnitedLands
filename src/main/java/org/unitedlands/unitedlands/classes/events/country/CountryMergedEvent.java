package org.unitedlands.unitedlands.classes.events.country;

import org.unitedlands.unitedlands.classes.Country;
import org.unitedlands.unitedlands.classes.events.base.CountryEvent;

public class CountryMergedEvent extends CountryEvent {

    private final Country merged;

    public CountryMergedEvent(Country prevailing, Country merged) {
        super(prevailing);
        this.merged = merged;
    }

    public Country getMerged() {
        return merged;
    }

}
