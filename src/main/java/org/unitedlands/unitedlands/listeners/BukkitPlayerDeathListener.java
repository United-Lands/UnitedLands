package org.unitedlands.unitedlands.listeners;

import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.unitedlands.annotations.UnitedListener;
import org.unitedlands.unitedlands.classes.PlotTypeBehavior;
import org.unitedlands.unitedlands.managers.PermissionManager;
import org.unitedlands.unitedlands.classes.events.settlement.SettlementKeepInventoryEvent;
import org.unitedlands.unitedlands.managers.PlayerCacheManager;
import org.unitedlands.unitedlands.managers.UnitedLandsDataManager;
import org.unitedlands.unitedlands.utils.CoordinateUtils;

@UnitedListener
public class BukkitPlayerDeathListener implements Listener {

    @EventHandler(priority = EventPriority.LOW)
    public void onPlayerDeath(PlayerDeathEvent event) {
        var player = event.getEntity();
        var playerCache = PlayerCacheManager.instance().getPlayerCache(player);
        playerCache.setKeptInventoryOnDeath(false);

        var location = player.getLocation();
        if (!PermissionManager.instance().hasPlotBehavior(location, PlotTypeBehavior.KEEP_INVENTORY))
            return;

        var chunk = UnitedLandsDataManager.instance().getSettlementChunk(CoordinateUtils.locationToChunkCoordinates(location));
        if (chunk == null)
            return;

        var keepInventoryEvent = new SettlementKeepInventoryEvent(chunk.getSettlement(), chunk, player);
        keepInventoryEvent.callEvent();
        if (keepInventoryEvent.isCancelled())
            return;

        playerCache.setKeptInventoryOnDeath(true);
        event.setKeepInventory(true);
        event.getDrops().clear();
        event.setKeepLevel(true);
        event.setDroppedExp(0);
    }

}
