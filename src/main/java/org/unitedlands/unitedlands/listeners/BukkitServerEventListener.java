package org.unitedlands.unitedlands.listeners;

import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.server.ServerLoadEvent;
import org.unitedlands.annotations.UnitedListener;
import org.unitedlands.unitedlands.UnitedLands;
import org.unitedlands.unitedlands.managers.IntegrationManager;
import org.unitedlands.unitedlands.managers.UnitedLandsEconomyManager;
import org.unitedlands.unitedlands.schedulers.NewDayScheduler;
import org.unitedlands.unitedlands.managers.UnitedLandsDataManager;

@UnitedListener 
public class BukkitServerEventListener implements Listener {
    
    @EventHandler
    public void onServerLoad(ServerLoadEvent event) {

        try {
            IntegrationManager.instance().getMapRenderer().initialize();
            UnitedLandsEconomyManager.instance().loadEconomy();
            UnitedLandsDataManager.instance().loadDataFromDatabase();
        } catch (Exception ex) {
            UnitedLands.instance().haltServer(ex.getMessage(), ex);
            return;
        }

        NewDayScheduler.instance().scheduleNewDay();
    }

}
