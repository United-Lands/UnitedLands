package org.unitedlands.unitedlands.listeners;

import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityDamageEvent.DamageCause;
import org.bukkit.event.player.PlayerQuitEvent;
import org.unitedlands.annotations.UnitedListener;
import org.unitedlands.unitedlands.managers.FlightManager;

@UnitedListener
public class BukkitFlightListener implements Listener {

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onFallDamage(EntityDamageEvent event) {
        if (event.getCause() != DamageCause.FALL)
            return;
        if (event.getEntity() instanceof Player player && FlightManager.instance().consumeFallProtection(player))
            event.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onPlayerQuit(PlayerQuitEvent event) {
        FlightManager.instance().clearPlayer(event.getPlayer().getUniqueId());
    }

}
