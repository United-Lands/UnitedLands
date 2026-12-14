package org.unitedlands.unitedlands.managers;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.unitedlands.unitedlands.classes.Citizen;
import org.unitedlands.unitedlands.classes.PlaytimeRecord;
import org.unitedlands.unitedlands.classes.configs.UnitedLandsConfig;
import org.unitedlands.utils.United;

public class PlaytimeManager {

    private static PlaytimeManager instance;

    public static PlaytimeManager instance() {
        return instance;
    }

    private final Map<UUID, Long> logons = new ConcurrentHashMap<>();

    public PlaytimeManager() {
        instance = this;

        long now = System.currentTimeMillis();
        for (Player player : Bukkit.getOnlinePlayers())
            logons.put(player.getUniqueId(), now);
    }

    public void startSession(Player player) {
        logons.put(player.getUniqueId(), System.currentTimeMillis());
    }

    public void endSession(Player player) {
        var logon = logons.remove(player.getUniqueId());
        if (logon == null) {
            United.logger().error("Could not retrieve logon time of player " + player.getUniqueId());
            return;
        }
        recordPlaytime(player.getUniqueId(), logon, System.currentTimeMillis());
    }

    public void endAllSessions() {
        long now = System.currentTimeMillis();
        int recorded = 0;
        for (UUID playerUuid : List.copyOf(logons.keySet())) {
            var logon = logons.remove(playerUuid);
            if (logon == null)
                continue;
            if (recordPlaytime(playerUuid, logon, now))
                recorded++;
        }
        if (recorded > 0)
            United.logger().info("Recorded playtime of " + recorded + " online player(s) on shutdown.", "UnitedLands");
    }

    private boolean recordPlaytime(UUID playerUuid, long logon, long logoff) {
        var playtime = logoff - logon;
        if (playtime < UnitedLandsConfig.get().general().playtimeRecordThreshold() * 1000) {
            United.logger().info("Playtime of player " + playerUuid + " below threshold, skiping.");
            return false;
        }

        var dataManager = UnitedLandsDataManager.instance();

        PlaytimeRecord record = new PlaytimeRecord();
        record.setUuid(UUID.randomUUID());
        record.setPlayerUuid(playerUuid);
        record.setLogon(logon);
        record.setLogoff(logoff);
        record.setPlaytime(playtime);
        dataManager.createPlaytimeRecordDbData(record);

        Citizen citizen = dataManager.getCitizen(playerUuid);
        if (citizen == null) {
            United.logger().error("Could not retrieve citizen data of player " + playerUuid);
            return true;
        }
        citizen.setTotalPlaytime(citizen.getTotalPlaytime() + playtime);
        citizen.save();
        return true;
    }

}
