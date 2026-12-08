package org.unitedlands.unitedlands.listeners;

import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.unitedlands.annotations.UnitedListener;
import org.unitedlands.unitedlands.classes.events.DataLoadedEvent;
import org.unitedlands.unitedlands.managers.TitleManager;

@UnitedListener
public class TitleConfigListener implements Listener {

    @EventHandler
    public void onDataLoaded(DataLoadedEvent event) {
        TitleManager.instance().validateTitleConfig();
    }

}
