package org.unitedlands.unitedlands.integrations.discordsrv;

import java.util.Collections;
import java.util.Locale;
import java.util.Map;
import java.util.WeakHashMap;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.event.player.AsyncPlayerChatEvent;
import org.unitedlands.unitedlands.UnitedLands;
import org.unitedlands.unitedlands.managers.ChatChannelManager;

import github.scarsz.discordsrv.DiscordSRV;
import github.scarsz.discordsrv.api.Subscribe;
import github.scarsz.discordsrv.api.events.GameChatMessagePreProcessEvent;
import io.papermc.paper.event.player.AsyncChatEvent;

@SuppressWarnings("deprecation")
public class DiscordSRVIntegration {

    private final Map<Event, String> chatEventChannels = Collections.synchronizedMap(new WeakHashMap<>());

    public void register() {
        DiscordSRV.api.subscribe(this);
    }

    public void unregister() {
        DiscordSRV.api.unsubscribe(this);
        chatEventChannels.clear();
    }

    public void recordChannel(Event chatEvent, String channelKey) {
        chatEventChannels.put(chatEvent, channelKey);
    }

    public void forwardDirectMessage(Player player, String channelKey, String message) {
        var gameChannel = toGameChannel(channelKey);
        if (!isMapped(gameChannel))
            return;
        Bukkit.getScheduler().runTaskAsynchronously(UnitedLands.instance(),
                () -> DiscordSRV.getPlugin().processChatMessage(player, message, gameChannel, false));
    }

    @Subscribe
    public void onGameChatMessagePreProcess(GameChatMessagePreProcessEvent event) {
        var trigger = event.getTriggeringBukkitEvent();
        if (!(trigger instanceof AsyncChatEvent) && !(trigger instanceof AsyncPlayerChatEvent))
            return;

        var channelKey = chatEventChannels.remove(trigger);
        if (channelKey == null) {
            var channel = ChatChannelManager.instance().getPlayerChannel(event.getPlayer());
            channelKey = channel != null ? channel.getKey() : null;
        }

        if (channelKey == null) {
            event.setCancelled(true);
            return;
        }

        var gameChannel = toGameChannel(channelKey);
        if (!isMapped(gameChannel)) {
            event.setCancelled(true);
            return;
        }

        event.setChannel(gameChannel);
    }

    private String toGameChannel(String channelKey) {
        return channelKey.toLowerCase(Locale.ROOT);
    }

    private boolean isMapped(String gameChannel) {
        var plugin = DiscordSRV.getPlugin();
        return plugin.getJda() != null && plugin.getDestinationTextChannelForGameChannelName(gameChannel) != null;
    }

}
