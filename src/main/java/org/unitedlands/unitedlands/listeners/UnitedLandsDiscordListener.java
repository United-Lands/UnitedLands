package org.unitedlands.unitedlands.listeners;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Function;

import org.bukkit.Bukkit;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.unitedlands.annotations.UnitedListener;
import org.unitedlands.unitedlands.UnitedLands;
import org.unitedlands.unitedlands.classes.Citizen;
import org.unitedlands.unitedlands.classes.GeopolObject;
import org.unitedlands.unitedlands.classes.configs.UnitedLandsConfig;
import org.unitedlands.unitedlands.classes.configs.UnitedLandsConfig.DiscordEmbeds;
import org.unitedlands.unitedlands.classes.configs.UnitedLandsConfig.DiscordPingRoles;
import org.unitedlands.unitedlands.classes.configs.UnitedLandsConfig.DiscordSettings;
import org.unitedlands.unitedlands.classes.events.country.CountryBankruptEvent;
import org.unitedlands.unitedlands.classes.events.country.CountryCreatedEvent;
import org.unitedlands.unitedlands.classes.events.country.CountryMergedEvent;
import org.unitedlands.unitedlands.classes.events.country.CountryRemovalCause;
import org.unitedlands.unitedlands.classes.events.country.CountryRemovedEvent;
import org.unitedlands.unitedlands.classes.events.region.RegionClaimStartedEvent;
import org.unitedlands.unitedlands.classes.events.region.RegionClaimedEvent;
import org.unitedlands.unitedlands.classes.events.settlement.SettlementBankruptEvent;
import org.unitedlands.unitedlands.classes.events.settlement.SettlementCreatedEvent;
import org.unitedlands.unitedlands.classes.events.settlement.SettlementMergedEvent;
import org.unitedlands.unitedlands.classes.events.settlement.SettlementRemovalCause;
import org.unitedlands.unitedlands.classes.events.settlement.SettlementRemovedEvent;
import org.unitedlands.unitedlands.managers.UnitedLandsEconomyManager;
import org.unitedlands.utils.United;

@UnitedListener
public class UnitedLandsDiscordListener implements Listener {

    @EventHandler(priority = EventPriority.MONITOR)
    public void onSettlementCreated(SettlementCreatedEvent event) {
        var settlement = event.getSettlement();
        var home = settlement.getHomeChunkCoordinates();
        send(DiscordEmbeds::settlementCreated, DiscordPingRoles::geopolInfo, Map.of(
                "settlement", settlement.getCleanName(),
                "mayor", citizenName(settlement.getMayor()),
                "region", settlement.getRegion() != null ? settlement.getRegion().getCleanName() : noValue(),
                "world", home.getWorldName(),
                "x", String.valueOf(home.getX() * 16 + 8),
                "z", String.valueOf(home.getZ() * 16 + 8)));
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onSettlementBankrupt(SettlementBankruptEvent event) {
        var costs = UnitedLandsConfig.get().economy().costs().settlement();
        var settlement = event.getSettlement();
        var values = bankruptcyValues(settlement, costs.bankruptcyStopThreshold(), costs.bankruptcyGracePeriod());
        values.put("settlement", settlement.getCleanName());
        send(DiscordEmbeds::settlementBankrupt, DiscordPingRoles::geopolFinancial, values);
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onSettlementRemoved(SettlementRemovedEvent event) {
        if (event.getCause() == SettlementRemovalCause.MERGE)
            return;

        send(DiscordEmbeds::settlementRemoved, DiscordPingRoles::geopolInfo, Map.of(
                "settlement", event.getSettlement().getCleanName(),
                "cause", causeLabel(event.getCause() != null ? event.getCause().name() : null)));
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onSettlementMerged(SettlementMergedEvent event) {
        send(DiscordEmbeds::settlementMerged, DiscordPingRoles::geopolInfo, Map.of(
                "settlement", event.getMerged().getCleanName(),
                "prevailing", event.getSettlement().getCleanName()));
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onCountryCreated(CountryCreatedEvent event) {
        var country = event.getCountry();
        send(DiscordEmbeds::countryCreated, DiscordPingRoles::geopolInfo, Map.of(
                "country", country.getCleanName(),
                "leader", citizenName(country.getLeader()),
                "capital", country.getCapital() != null ? country.getCapital().getCleanName() : noValue()));
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onCountryBankrupt(CountryBankruptEvent event) {
        var costs = UnitedLandsConfig.get().economy().costs().country();
        var country = event.getCountry();
        var values = bankruptcyValues(country, costs.bankruptcyStopThreshold(), costs.bankruptcyGracePeriod());
        values.put("country", country.getCleanName());
        send(DiscordEmbeds::countryBankrupt, DiscordPingRoles::geopolFinancial, values);
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onCountryRemoved(CountryRemovedEvent event) {
        if (event.getCause() == CountryRemovalCause.MERGE)
            return;

        send(DiscordEmbeds::countryRemoved, DiscordPingRoles::geopolInfo, Map.of(
                "country", event.getCountry().getCleanName(),
                "cause", causeLabel(event.getCause() != null ? event.getCause().name() : null)));
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onCountryMerged(CountryMergedEvent event) {
        send(DiscordEmbeds::countryMerged, DiscordPingRoles::geopolInfo, Map.of(
                "country", event.getMerged().getCleanName(),
                "prevailing", event.getCountry().getCleanName()));
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onRegionClaimStarted(RegionClaimStartedEvent event) {
        var region = event.getRegion();
        long start = region.getClaimStartTime() != null ? region.getClaimStartTime() : System.currentTimeMillis();
        long end = region.getClaimEndTime() != null ? region.getClaimEndTime() : start;
        send(DiscordEmbeds::regionClaimStarted, DiscordPingRoles::geopolClaims, Map.of(
                "country", event.getCountry().getCleanName(),
                "region", region.getCleanName(),
                "player", event.getPlayer() != null ? event.getPlayer().getName() : noValue(),
                "duration", United.formatter().formatDuration(end - start),
                "cost", UnitedLandsEconomyManager.instance().format(region.getClaimCost()),
                "end-timestamp", String.valueOf(end / 1000)));
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onRegionClaimed(RegionClaimedEvent event) {
        send(DiscordEmbeds::regionClaimed, DiscordPingRoles::geopolClaims, Map.of(
                "country", event.getCountry() != null ? event.getCountry().getCleanName() : noValue(),
                "region", event.getRegion().getCleanName()));
    }

    private Map<String, String> bankruptcyValues(GeopolObject object, int threshold, long gracePeriodSeconds) {
        var economy = UnitedLandsEconomyManager.instance();
        long since = object.getBankruptcyTimestamp() != null ? object.getBankruptcyTimestamp() : System.currentTimeMillis();

        var values = new HashMap<String, String>();
        values.put("balance", economy.format(economy.getBalance(object.getUuid())));
        values.put("threshold", economy.format(threshold));
        values.put("grace-period", United.formatter().formatDuration(gracePeriodSeconds * 1000));
        values.put("removal-timestamp", String.valueOf(since / 1000 + gracePeriodSeconds));
        return values;
    }

    private void send(Function<DiscordEmbeds, String> embedSelector, Function<DiscordPingRoles, String> pingRoleSelector,
            Map<String, String> values) {
        DiscordSettings settings = UnitedLandsConfig.get().discord();
        var webhookUrl = settings.webhookUrl();
        if (webhookUrl == null || !webhookUrl.startsWith("https://"))
            return;

        var embed = embedSelector.apply(settings.embeds());
        if (embed == null || embed.isBlank())
            return;

        var pingRoleId = pingRoleSelector.apply(settings.pingRoles());
        Bukkit.getScheduler().runTaskAsynchronously(UnitedLands.instance(),
                () -> United.discord().sendEmbed(webhookUrl, embed, pingRoleId, values));
    }

    private String causeLabel(String cause) {
        var causes = UnitedLandsConfig.get().discord().removalCauses();
        if (cause == null)
            return causes.plugin();

        return switch (cause) {
            case "PLAYER"     -> causes.player();
            case "ADMIN"      -> causes.admin();
            case "BANKRUPTCY" -> causes.bankruptcy();
            case "WAR"        -> causes.war();
            default           -> causes.plugin();
        };
    }

    private String citizenName(Citizen citizen) {
        return citizen != null && citizen.getName() != null ? citizen.getName() : noValue();
    }

    private String noValue() {
        return UnitedLandsConfig.get().discord().noValue();
    }

}
