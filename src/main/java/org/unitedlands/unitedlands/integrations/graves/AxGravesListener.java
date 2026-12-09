package org.unitedlands.unitedlands.integrations.graves;

import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.unitedlands.annotations.UnitedListener;
import org.unitedlands.unitedlands.managers.UnitedLandsDataManager;
import org.unitedlands.utils.United;

import com.artillexstudios.axgraves.api.events.GravePreSpawnEvent;
import org.unitedlands.unitedlands.managers.PlayerCacheManager;

@UnitedListener (
    requirePlugins = "AxGraves"
)
public class AxGravesListener implements Listener {

    @EventHandler(priority = EventPriority.LOW)
    public void onGraveCreate(GravePreSpawnEvent event) {
        
        var location = event.getLocation();
        var player = event.getPlayer();

        if (PlayerCacheManager.instance().getPlayerCache(player).hasKeptInventoryOnDeath()) {
            event.setCancelled(true);
            return;
        }

        var settlement = UnitedLandsDataManager.instance().getSettlement(location);
        if (settlement == null)
            return;

        if (settlement.isBanished(player)) {
            United.messenger().send(player, "player.settlement.banish-punishment");
            event.setCancelled(true);
        }

    }

}
