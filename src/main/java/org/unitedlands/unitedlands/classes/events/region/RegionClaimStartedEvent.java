package org.unitedlands.unitedlands.classes.events.region;

import org.bukkit.entity.Player;
import org.unitedlands.unitedlands.classes.Country;
import org.unitedlands.unitedlands.classes.Region;
import org.unitedlands.unitedlands.classes.events.base.RegionEvent;

public class RegionClaimStartedEvent extends RegionEvent {

    private final Player player;
    private final Country country;

    public RegionClaimStartedEvent(Player player, Region region, Country country) {
        super(region);
        this.player = player;
        this.country = country;
    }

    public Player getPlayer() {
        return player;
    }

    public Country getCountry() {
        return country;
    }

}
