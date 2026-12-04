package org.unitedlands.unitedlands.integrations.Towny;

import java.util.List;
import java.util.stream.Collectors;

import com.palmergames.bukkit.towny.TownyAPI;
import com.palmergames.bukkit.towny.object.Nation;
import com.palmergames.bukkit.towny.object.Resident;
import com.palmergames.bukkit.towny.object.Town;

public class TownyProvider {

    private TownyAPI townyAPI;

    public TownyProvider() {
        townyAPI = TownyAPI.getInstance();
    }

    public List<String> getTownNames() {
        return townyAPI.getTowns().stream().map(Town::getName).collect(Collectors.toList());
    }

    public List<Town> getTowns() {
        return townyAPI.getTowns();
    }

    public Town getTown(String name) {
        return townyAPI.getTown(name);
    }

    public List<Nation> getNations() {
        return townyAPI.getNations();
    }

    public List<Resident> getResidents() {
        return townyAPI.getResidents();
    }

}
