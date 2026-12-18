package org.unitedlands.unitedlands.managers;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.stream.Collectors;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.unitedlands.unitedlands.classes.BankRecord;
import org.unitedlands.unitedlands.classes.BankRecordTransactionType;
import org.unitedlands.unitedlands.classes.Citizen;
import org.unitedlands.unitedlands.classes.Coordinates;
import org.unitedlands.unitedlands.classes.Country;
import org.unitedlands.unitedlands.classes.GeopolObject;
import org.unitedlands.unitedlands.classes.PlaytimeRecord;
import org.unitedlands.unitedlands.classes.Region;
import org.unitedlands.unitedlands.classes.RegionIndex;
import org.unitedlands.unitedlands.classes.Settlement;
import org.unitedlands.unitedlands.classes.SettlementChunk;
import org.unitedlands.unitedlands.classes.ULCINCRecord;
import org.unitedlands.unitedlands.classes.configs.UnitedLandsConfig;
import org.unitedlands.unitedlands.classes.events.DataLoadedEvent;
import org.unitedlands.unitedlands.classes.events.citizen.CitizenUpdatedEvent;
import org.unitedlands.unitedlands.classes.events.country.CountryCreatedEvent;
import org.unitedlands.unitedlands.classes.events.country.CountryMergedEvent;
import org.unitedlands.unitedlands.classes.events.country.CountryPreCapitalChangeEvent;
import org.unitedlands.unitedlands.classes.events.country.CountryPreCreateEvent;
import org.unitedlands.unitedlands.classes.events.country.CountryPreRemoveEvent;
import org.unitedlands.unitedlands.classes.events.country.CountryRemovalCause;
import org.unitedlands.unitedlands.classes.events.country.CountryRemovedEvent;
import org.unitedlands.unitedlands.classes.events.country.CountryUpdatedEvent;
import org.unitedlands.unitedlands.classes.events.region.RegionCreatedEvent;
import org.unitedlands.unitedlands.classes.events.region.RegionPreUnclaimEvent;
import org.unitedlands.unitedlands.classes.events.region.RegionRemovedEvent;
import org.unitedlands.unitedlands.classes.events.region.RegionUpdatedEvent;
import org.unitedlands.unitedlands.classes.events.settlement.SettlementCitizenAddCause;
import org.unitedlands.unitedlands.classes.events.settlement.SettlementCitizenRemovalCause;
import org.unitedlands.unitedlands.classes.events.settlement.SettlementCountryLeaveCause;
import org.unitedlands.unitedlands.classes.events.settlement.SettlementCreatedEvent;
import org.unitedlands.unitedlands.classes.events.settlement.SettlementMergedEvent;
import org.unitedlands.unitedlands.classes.events.settlement.SettlementPlayerLeaveEvent;
import org.unitedlands.unitedlands.classes.events.settlement.SettlementPreCitizenAddEvent;
import org.unitedlands.unitedlands.classes.events.settlement.SettlementPreCitizenRemoveEvent;
import org.unitedlands.unitedlands.classes.events.settlement.SettlementPreLeaveCountryEvent;
import org.unitedlands.unitedlands.classes.events.settlement.SettlementPreRemoveEvent;
import org.unitedlands.unitedlands.classes.events.settlement.SettlementPreUnclaimEvent;
import org.unitedlands.unitedlands.classes.events.settlement.SettlementRemovalCause;
import org.unitedlands.unitedlands.classes.events.settlement.SettlementRemovedEvent;
import org.unitedlands.unitedlands.classes.events.settlement.SettlementUnclaimEvent;
import org.unitedlands.unitedlands.classes.events.settlement.SettlementUpdatedEvent;
import org.unitedlands.unitedlands.classes.events.settlementchunk.SettlementChunkCreatedEvent;
import org.unitedlands.unitedlands.classes.events.settlementchunk.SettlementChunkRemovedEvent;
import org.unitedlands.unitedlands.classes.events.settlementchunk.SettlementChunkUpdatedEvent;
import org.unitedlands.unitedlands.utils.CoordinateUtils;
import org.unitedlands.unitedlands.utils.PreActionUtils;
import org.unitedlands.utils.United;

public class UnitedLandsDataManager {

    private static UnitedLandsDataManager instance;

    public static UnitedLandsDataManager instance() {
        return instance;
    }

    private final DatabaseManager databaseManager;

    public DatabaseManager getDatabaseManager() {
        return databaseManager;
    }

    private final Map<UUID, Citizen> citizens = new ConcurrentHashMap<>();
    private final Map<UUID, Settlement> settlements = new ConcurrentHashMap<>();
    private final Map<Coordinates, SettlementChunk> settlementChunks = new ConcurrentHashMap<>();
    private final Map<UUID, Region> regions = new ConcurrentHashMap<>();
    private final Map<UUID, Country> countries = new ConcurrentHashMap<>();

    private RegionIndex regionIndex;

    private LRUCache<Coordinates, Region> coordinateRegionCache = new LRUCache<>(5000);

    public UnitedLandsDataManager() {
        instance = this;

        databaseManager = new DatabaseManager();
        databaseManager.initialize();
    }

    private static final long LOAD_TIMEOUT_SECONDS = 120;

    public void loadDataFromDatabase() {

        CompletableFuture<List<Country>> countryFuture = databaseManager.getCountryService().loadAllAsync();
        CompletableFuture<List<Region>> regionFuture = databaseManager.getRegionService().loadAllAsync();
        CompletableFuture<List<Settlement>> settlementFuture = databaseManager.getSettlementService().loadAllAsync();
        CompletableFuture<List<SettlementChunk>> settlementChunkFuture = databaseManager.getSettlementChunkService()
                .loadAllAsync();
        CompletableFuture<List<Citizen>> citizenFuture = databaseManager.getCitizenService().loadAllAsync();

        try {
            CompletableFuture.allOf(countryFuture, settlementFuture, settlementChunkFuture, regionFuture, citizenFuture)
                    .get(LOAD_TIMEOUT_SECONDS, TimeUnit.SECONDS);
        } catch (TimeoutException ex) {
            throw new IllegalStateException(
                    "Loading data from the database timed out after " + LOAD_TIMEOUT_SECONDS + " seconds.", ex);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Loading data from the database was interrupted.", ex);
        } catch (ExecutionException ex) {
            var cause = ex.getCause() instanceof CompletionException && ex.getCause().getCause() != null
                    ? ex.getCause().getCause()
                    : ex.getCause();
            throw new IllegalStateException("Loading data from the database failed: " + cause.getMessage(), cause);
        }

        try {
            buildCountries(countryFuture.join());
            buildRegions(regionFuture.join());
            buildSettlements(settlementFuture.join(), settlementChunkFuture.join());
            buildCitizens(citizenFuture.join());
            validateGeopolProperties();
        } catch (Exception ex) {
            throw new IllegalStateException("Building the loaded data failed: " + ex.getMessage(), ex);
        }

        new DataLoadedEvent().callEvent();
    }

    public void buildCitizens(List<Citizen> loadedCitizens) {
        for (Citizen citizen : loadedCitizens) {
            citizens.put(citizen.getUuid(), citizen);
        }
        United.logger().info("Loaded " + loadedCitizens.size() + " citizens to memory.", "UnitedLands");
    }

    public void buildSettlements(List<Settlement> loadedSettlements, List<SettlementChunk> loadedSettlementChunks) {
        for (var settlement : loadedSettlements) {
            settlements.put(settlement.getUuid(), settlement);

            if (settlement.hasRegion()) {
                settlement.getRegion().addSettlement(settlement);
            }
            if (settlement.hasCountry()) {
                settlement.getCountry().addSettlement(settlement);
            }
        }
        United.logger().info("Loaded " + loadedSettlements.size() + " settlements to memory.", "UnitedLands");

        int skippedChunks = 0;
        for (var settlementChunk : loadedSettlementChunks) {
            var settlement = settlements.get(settlementChunk.getSettlementUuid());
            if (settlement == null) {
                skippedChunks++;
                United.logger().error("Skipping settlement chunk " + settlementChunk.getUuid() + " at "
                        + settlementChunk.getWorldName() + " " + settlementChunk.getCoordinates().getX() + "/" + settlementChunk.getCoordinates().getZ()
                        + ": its settlement " + settlementChunk.getSettlementUuid() + " does not exist.",
                        "UnitedLands");
                continue;
            }
            settlementChunks.put(settlementChunk.getCoordinates(), settlementChunk);
            settlement.addChunk(settlementChunk);
        }
        United.logger().info("Loaded " + (loadedSettlementChunks.size() - skippedChunks)
                + " settlement chunks to memory.", "UnitedLands");
        if (skippedChunks > 0)
            United.logger().warning(skippedChunks + " orphaned settlement chunk(s) were skipped and are unclaimed.",
                    "UnitedLands");
    }

    public void buildRegions(List<Region> loadedRegions) {
        for (var region : loadedRegions) {
            region.calculateBounds();
            regions.put(region.getUuid(), region);
            if (region.hasCountry()) {
                region.getCountry().addRegion(region);
            }
            if (region.getClaimEndTime() != null) {
                region.startClaimTask();
            }
        }

        buildRegionIndex();

        United.logger().info("Loaded " + regions.size() + " regions to memory.", "UnitedLands");
    }

    public void buildRegionIndex() {
        regionIndex = new RegionIndex();

        var bounds = UnitedLandsConfig.get().worldBounds();
        double worldXMin, worldXMax, worldZMin, worldZMax;
        if (bounds.minX() < bounds.maxX() && bounds.minZ() < bounds.maxZ()) {
            worldXMin = bounds.minX();
            worldXMax = bounds.maxX();
            worldZMin = bounds.minZ();
            worldZMax = bounds.maxZ();
        } else {
            worldXMin = UnitedLandsConfig.get().importSetting().offsetX() * -1d;
            worldXMax = UnitedLandsConfig.get().importSetting().offsetX();
            worldZMin = UnitedLandsConfig.get().importSetting().offsetY() * -1d;
            worldZMax = UnitedLandsConfig.get().importSetting().offsetY();
        }

        United.logger().info(
                "Using world bounds " + worldXMin + " | " + worldZMin + " - " + worldXMax + " | " + worldZMax,
                "UnitedLands");

        regionIndex.build(regions.values(), worldXMin, worldZMin, worldXMax, worldZMax);
        coordinateRegionCache.clear();
        PlayerCacheManager.instance().rebuildOnlinePlayerCaches();
    }

    public void buildCountries(List<Country> loadedCountries) {
        for (var country : loadedCountries) {
            countries.put(country.getUuid(), country);
        }
        United.logger().info("Loaded " + countries.size() + " countries to memory.", "UnitedLands");
    }

    private void validateGeopolProperties() {

        // Make sure all geopol objects have the correct attributes and properties

        for (var country : countries.values()) {
            boolean changed = false;
            if (country.getSpawn() == null) {
                var capital = country.getCapital();
                if (capital != null && capital.getSpawn() != null) {
                    United.logger().info("Country " + country.getName() + " has no spawn, using capital spawn...");
                    country.setSpawn(capital.getSpawn());
                    changed = true;
                } else {
                    United.logger().warning("Country " + country.getName()
                            + " has no spawn and no capital spawn to fall back to.");
                }
            }
            if (changed)
                country.save();
        }

    }

    public void clearData() {
        settlements.clear();
        settlementChunks.clear();
        regions.clear();
        countries.clear();
    }

    //#region Generic

    // **************************************************
    // Generic
    // **************************************************

    public GeopolObject getGeopolObject(UUID uuid) {
        if (uuid == null)
            return null;
        if (countries.containsKey(uuid))
            return getCountry(uuid);
        if (regions.containsKey(uuid))
            return getRegion(uuid);
        if (settlements.containsKey(uuid))
            return getSettlement(uuid);
        return null;
    }

    
    public GeopolObject getGeopolObject(String name) {
        var country = countries.values().stream().filter(c -> c.getName().equals(name)).findFirst().orElse(null);
        if (country != null)
            return country;
        var region = regions.values().stream().filter(c -> c.getName().equals(name)).findFirst().orElse(null);
        if (region != null)
            return region;
        var settlement = settlements.values().stream().filter(c -> c.getName().equals(name)).findFirst().orElse(null);
        if (settlement != null)
            return settlement;
        return null;
    }



    //#endregion

    // #region Citizens

    // **************************************************
    // Citizens
    // **************************************************

    // Database operations

    public void createCitizenDbData(Citizen citizen) {
        databaseManager.getCitizenService().createAsync(citizen);
        registerCitizen(citizen);
    }

    public void saveCitizen(Citizen citizen) {
        databaseManager.getCitizenService().updateAsync(citizen);
        new CitizenUpdatedEvent(citizen).callEvent();
    }

    public void updateCitizenDbData(Collection<Citizen> citizens) {
        databaseManager.getCitizenService().updateAllAsync(citizens);
    }

    public void removeCitizenDbData(Citizen citizen) {
        databaseManager.getCitizenService().deleteAsync(citizen);
        unregisterCitizen(citizen);
    }

    // Cache operations

    public Collection<Citizen> getCitizens() {
        return citizens.values();
    }

    public Citizen getCitizen(Player player) {
        return citizens.get(player.getUniqueId());
    }

    public Citizen getCitizen(UUID uuid) {
        return uuid == null ? null : citizens.get(uuid);
    }

    public Citizen getCitizen(String name) {
        return citizens.values().stream().filter(c -> name.equalsIgnoreCase(c.getName())).findFirst().orElse(null);
    }

    public List<String> getCitizenNames() {
        return citizens.values().stream().map(Citizen::getName).collect(Collectors.toList());
    }

    public void registerCitizen(Citizen citizen) {
        citizens.put(citizen.getUuid(), citizen);
    }

    public void unregisterCitizen(Citizen citizen) {
        citizens.remove(citizen.getUuid(), citizen);
    }

    // #endregion

    // #region Settlements

    // **************************************************
    // Settlements
    // **************************************************

    public Settlement createSettlement(String name, Coordinates coords, Location spawn, Region region, Citizen mayor) {

        if (mayor != null && !UnitedLandsEconomyManager.instance().withdraw(mayor.getUuid(),
                UnitedLandsConfig.get().economy().costs().settlement().createCosts(),
                BankRecordTransactionType.CREATION,
                "Settlement creation payment"))
            return null;

        Settlement settlement = new Settlement();
        settlement.setUuid(UUID.randomUUID());
        settlement.setName(name);
        settlement.setFoundingTimestamp(System.currentTimeMillis());
        settlement.setWorld(coords.getWorld());
        settlement.setHomeChunkCoordinates(coords);
        settlement.setSpawn(spawn);
        settlement.setVisitorSpawn(spawn);

        if (region != null) {

            settlement.setRegion(region);
            region.addSettlement(settlement);

            if (region.hasCountry()) {
                var country = region.getCountry();
                settlement.setCountry(country);
                country.addSettlement(settlement);
            }
        }

        var chunk = new SettlementChunk();
        chunk.setUuid(UUID.randomUUID());
        chunk.setCoordinates(coords);
        chunk.setWorld(coords.getWorld());
        chunk.setClaimTimestamp(System.currentTimeMillis());
        chunk.setSettlement(settlement);

        settlement.addChunk(chunk);

        // Mayor may be null if settlement is created via Admin command

        if (mayor != null) {

            settlement.addCitizen(mayor);
            settlement.setFounder(mayor.getOfflinePlayer());

            mayor.setSettlement(settlement);
            mayor.addSettlementRank("mayor");
            mayor.save();
        }

        UnitedLandsEconomyManager.instance().createAccount(settlement.getUuid(), settlement.getName());

        UnitedLandsDataManager.instance().createSettlementDbData(settlement);

        return settlement;
    }

    public boolean mergeSettlements(Settlement prevailing, Settlement merging, CommandSender initiator) {

        if (prevailing.equals(merging))
            return false;

        if (!PreActionUtils.call(new SettlementPreRemoveEvent(merging, SettlementRemovalCause.MERGE, initiator)))
            return false;

        PlayerCacheManager.instance().clearPlayerCachesForSettlement(merging);

        for (var chunk : new HashSet<>(merging.getChunks())) {
            merging.removeChunk(chunk);
            chunk.setSettlement(prevailing);
            prevailing.addChunk(chunk);
            chunk.save();
        }

        boolean sameCountry = Objects.equals(prevailing.getCountryUuid(), merging.getCountryUuid());
        for (var citizen : new HashSet<>(merging.getCitizens())) {
            citizen.setSettlement(prevailing);
            citizen.removeSettlementRanks();
            if (!sameCountry) {
                citizen.removeCountryRanks();
                removeRegionAdministrations(citizen);
            }
            citizen.save();
            prevailing.addCitizen(citizen);
        }
        merging.setCitizens(new HashSet<>());

        var mergingBalance = UnitedLandsEconomyManager.instance().getBalance(merging.getUuid());
        if (mergingBalance.signum() > 0)
            UnitedLandsEconomyManager.instance().deposit(prevailing.getUuid(),
                    mergingBalance,
                    BankRecordTransactionType.SYSTEM,
                    "Merging of settlement bank of " + merging.getName());

        deleteSettlement(merging, SettlementRemovalCause.MERGE);

        prevailing.saveAndRender();
        PlayerCacheManager.instance().rebuildOnlinePlayerCaches();
        new SettlementMergedEvent(prevailing, merging).callEvent();
        return true;
    }

    public boolean unclaimSettlementChunk(SettlementChunk chunk, CommandSender initiator) {
        var settlement = chunk.getSettlement();
        var chunkCoords = chunk.getCoordinates();

        if (!PreActionUtils.call(new SettlementPreUnclaimEvent(settlement, chunk, initiator)))
            return false;

        settlement.removeChunk(chunk);
        new SettlementUnclaimEvent(settlement, chunkCoords).callEvent();
        removeSettlementChunkDbData(chunk);
        settlement.saveAndRender();
        return true;
    }

    public boolean addCitizenToSettlement(Settlement settlement, Citizen citizen, SettlementCitizenAddCause cause, CommandSender initiator) {

        if (!PreActionUtils.call(new SettlementPreCitizenAddEvent(settlement, citizen, cause, initiator)))
            return false;

        settlement.addCitizen(citizen);
        settlement.saveAndRender();

        citizen.setSettlement(settlement);
        citizen.save();

        PlayerCacheManager.instance().refreshAllMemberships();
        return true;
    }

    public boolean removeCitizenFromSettlement(Settlement settlement, Citizen citizen, SettlementCitizenRemovalCause cause, CommandSender initiator) {

        if (!PreActionUtils.call(new SettlementPreCitizenRemoveEvent(settlement, citizen, cause, initiator)))
            return false;

        settlement.removeCitizen(citizen);
        settlement.releaseChunksOwnedBy(citizen);
        settlement.saveAndRender();

        citizen.removeSettlementRanks();
        citizen.removeCountryRanks();
        citizen.removeSettlement();
        citizen.save();

        removeRegionAdministrations(citizen);
        PlayerCacheManager.instance().refreshAllMemberships();

        var player = citizen.getPlayer();
        if (player != null && player.isOnline()) {
            new SettlementPlayerLeaveEvent(settlement, player).callEvent();
            if (ChatChannelManager.instance().isInChannel(player, "SETTLEMENT"))
                ChatChannelManager.instance().switchChannel(player, "GLOBAL", null);
        }
        return true;
    }

    public void removeRegionAdministrations(Citizen citizen) {
        for (var region : getRegions()) {
            if (citizen.equals(region.getAdministrator())) {
                region.removeAdministrator();
                region.saveAndRender();
                PlayerCacheManager.instance().refreshMembershipsForRegion(region);
            }
        }
    }

    public boolean removeSettlement(Settlement settlement, SettlementRemovalCause cause, CommandSender initiator) {
        if (!PreActionUtils.call(new SettlementPreRemoveEvent(settlement, cause, initiator)))
            return false;
        deleteSettlement(settlement, cause);
        return true;
    }

    public boolean releaseSettlementFromCountry(Settlement settlement, SettlementCountryLeaveCause cause, CommandSender initiator) {
        var country = settlement.getCountry();
        if (country == null)
            return false;

        if (!PreActionUtils.call(new SettlementPreLeaveCountryEvent(settlement, country, cause, initiator)))
            return false;

        detachSettlementFromCountry(settlement, country);
        country.saveAndRender();
        return true;
    }

    public boolean changeCountryCapital(Country country, Settlement newCapital, CommandSender initiator) {
        if (!PreActionUtils.call(new CountryPreCapitalChangeEvent(country, country.getCapital(), newCapital, initiator)))
            return false;

        country.setCapital(newCapital);
        country.saveAndRender();
        return true;
    }

    public boolean unclaimRegion(Region region, CommandSender initiator) {
        var country = region.getCountry();
        if (country == null)
            return false;

        if (!PreActionUtils.call(new RegionPreUnclaimEvent(region, country, initiator)))
            return false;

        for (var settlement : region.getSettlements(country))
            detachSettlementFromCountry(settlement, country);

        region.removeCountry();
        region.saveAndRender();

        country.removeRegion(region);
        country.saveAndRender();

        TitleManager.instance().checkTitleRequirements(country, false);
        return true;
    }

    private void detachSettlementFromCountry(Settlement settlement, Country country) {
        for (var citizen : settlement.getCitizens()) {
            citizen.removeCountryRanks();
            citizen.save();
            removeRegionAdministrations(citizen);

            var player = citizen.getPlayer();
            if (player != null && player.isOnline() && ChatChannelManager.instance().isInChannel(player, "COUNTRY"))
                ChatChannelManager.instance().switchChannel(player, "GLOBAL", null);
        }

        settlement.removeCountry();
        settlement.saveAndRender();
        country.removeSettlement(settlement);
    }

    private void deleteSettlement(Settlement settlement, SettlementRemovalCause cause) {

        if (settlement.hasRegion()) {
            var region = settlement.getRegion();
            region.removeSettlement(settlement);
        }

        if (settlement.hasCountry()) {
            var country = settlement.getCountry();
            country.removeSettlement(settlement);
        }

        for (var settlementCitizen : settlement.getCitizens()) {
            settlementCitizen.removeSettlement();
            settlementCitizen.removeSettlementRanks();
            settlementCitizen.removeCountryRanks();
            settlementCitizen.save();
            removeRegionAdministrations(settlementCitizen);

            if (ChatChannelManager.instance().isInChannel(settlementCitizen.getPlayer(), "SETTLEMENT"))
                ChatChannelManager.instance().switchChannel(settlementCitizen.getPlayer(), "GLOBAL", null);
        }

        UnitedLandsEconomyManager.instance().deleteAccount(settlement.getUuid());
        UnitedLandsDataManager.instance().removeSettlementDbData(settlement, cause);
    }

    // Database operations

    public void createSettlementDbData(Settlement settlement) {
        databaseManager.getSettlementService().createAsync(settlement);
        databaseManager.getSettlementChunkService().createAllAsync(settlement.getChunks());
        registerSettlement(settlement);
        new SettlementCreatedEvent(settlement).callEvent();
    }

    public CompletableFuture<Void> createSettlementDbDataAsync(Settlement settlement) {
        var settlementFuture = databaseManager.getSettlementService().createAsync(settlement);
        var settlementChunkFuture = databaseManager.getSettlementChunkService().createAllAsync(settlement.getChunks());
        return CompletableFuture.allOf(settlementFuture, settlementChunkFuture);
    }

    public void saveSettlement(Settlement settlement, boolean visualChange) {
        databaseManager.getSettlementService().updateAsync(settlement);
        new SettlementUpdatedEvent(settlement, visualChange).callEvent();
    }

    public void removeSettlementDbData(Settlement settlement, SettlementRemovalCause cause) {
        databaseManager.getSettlementChunkService().deleteAllAsync(settlement.getChunks());
        databaseManager.getSettlementService().deleteAsync(settlement);

        unregisterSettlement(settlement);

        new SettlementRemovedEvent(settlement, cause).callEvent();
    }

    // Cache operations

    public void registerSettlement(Settlement settlement) {
        for (var chunk : settlement.getChunks())
            registerSettlementChunk(chunk);
        settlements.put(settlement.getUuid(), settlement);
    }

    public void unregisterSettlement(Settlement settlement) {
        for (var chunk : settlement.getChunks())
            unregisterSettlementChunk(chunk);
        settlements.remove(settlement.getUuid());
    }

    public Collection<Settlement> getSettlements() {
        return settlements.values();
    }

    public Settlement getSettlement(Location location) {
        var settlementChunk = settlementChunks.get(CoordinateUtils.locationToChunkCoordinates(location));
        if (settlementChunk != null)
            return settlementChunk.getSettlement();

        return null;
    }

    public Settlement getSettlement(Coordinates settlementCoordinates) {
        var settlementChunk = getSettlementChunk(settlementCoordinates);
        if (settlementChunk != null)
            return settlementChunk.getSettlement();

        return null;
    }

    public Settlement getSettlement(String name) {
        return settlements.values().stream().filter(r -> r.getName().equals(name)).findFirst().orElse(null);
    }

    public Settlement getSettlement(UUID settlementId) {
        return settlementId == null ? null : settlements.get(settlementId);
    }

    public Settlement getSettlement(Player player) {
        var citizen = getCitizen(player);
        if (citizen != null)
            return citizen.getSettlement();

        return null;
    }

    public List<String> getSettlementNames() {
        return settlements.values().stream().map(Settlement::getName).collect(Collectors.toList());
    }

    // #endregion

    // #region Settlement Chunks

    // **************************************************
    // Settlement Chunks
    // **************************************************

    // Database operations

    public void createSettlementChunkDbData(SettlementChunk settlementChunk) {
        databaseManager.getSettlementChunkService().createAsync(settlementChunk);
        registerSettlementChunk(settlementChunk);

        new SettlementChunkCreatedEvent(settlementChunk.getSettlement(), settlementChunk).callEvent();
    }

    public void saveSettlementChunk(SettlementChunk settlementChunk) {
        databaseManager.getSettlementChunkService().updateAsync(settlementChunk);
        new SettlementChunkUpdatedEvent(settlementChunk.getSettlement(), settlementChunk).callEvent();
    }

    public void removeSettlementChunkDbData(SettlementChunk settlementChunk) {
        databaseManager.getSettlementChunkService().deleteAsync(settlementChunk);
        unregisterSettlementChunk(settlementChunk);

        new SettlementChunkRemovedEvent(settlementChunk.getSettlement(), settlementChunk).callEvent();
    }

    // Cache operations

    public void registerSettlementChunk(SettlementChunk settlementChunk) {
        settlementChunks.put(settlementChunk.getCoordinates(), settlementChunk);
        PlayerCacheManager.instance().rebuildCachesInChunk(settlementChunk.getCoordinates());
    }

    public void unregisterSettlementChunk(SettlementChunk settlementChunk) {
        settlementChunks.remove(settlementChunk.getCoordinates());
        PlayerCacheManager.instance().rebuildCachesInChunk(settlementChunk.getCoordinates());
    }

    public SettlementChunk getSettlementChunk(Coordinates coords) {
        return coords == null ? null : settlementChunks.get(coords);
    }

    public SettlementChunk getSettlementChunk(Location location) {
        return settlementChunks.get(CoordinateUtils.locationToChunkCoordinates(location));
    }

    // #endregion

    // #region Regions

    // **************************************************
    // Regions
    // **************************************************

    // Database operations

    public void createRegionDbData(Region region) {
        databaseManager.getRegionService().createAsync(region);
        registerRegion(region);
        new RegionCreatedEvent(region).callEvent();
    }

    public void saveRegion(Region region, boolean visualChange) {
        databaseManager.getRegionService().updateAsync(region);
        new RegionUpdatedEvent(region, visualChange).callEvent();
    }

    public void removeRegionDbData(Region region) {
        databaseManager.getRegionService().deleteAsync(region);
        unregisterRegion(region);
        buildRegionIndex();
        new RegionRemovedEvent(region).callEvent();
    }

    // Cache operations

    public void registerRegion(Region region) {
        regions.put(region.getUuid(), region);
        coordinateRegionCache.clear();
    }

    public void unregisterRegion(Region region) {
        regions.remove(region.getUuid());
        coordinateRegionCache.clear();
    }

    public Collection<Region> getRegions() {
        return regions.values();
    }

    public Region getRegion(Location location) {
        return getRegion(CoordinateUtils.locationToChunkCenterCoordinates(location));
    }

    public Region getRegion(Coordinates coordinates) {
        if (!Bukkit.isPrimaryThread()) {
            if (!UnitedLandsConfig.get().general().worlds().contains(coordinates.getWorldName()))
                return null;
            return regionIndex.findRegion(coordinates.getX(), coordinates.getZ());
        }

        if (coordinateRegionCache.containsKey(coordinates)) {
            return coordinateRegionCache.get(coordinates);
        }

        if (!UnitedLandsConfig.get().general().worlds().contains(coordinates.getWorldName()))
            return null;

        var region = regionIndex.findRegion(coordinates.getX(), coordinates.getZ());
        coordinateRegionCache.put(coordinates, region);
        return region;
    }

    public Region getRegion(String name) {
        return regions.values().stream().filter(r -> r.getName().equals(name)).findFirst().orElse(null);
    }

    public Region getRegion(UUID regionId) {
        return regionId == null ? null : regions.get(regionId);
    }

    public List<String> getRegionNames() {
        return regions.values().stream().map(Region::getName).collect(Collectors.toList());
    }

    public Set<Region> getRegionClaimsOngoing(Country country) {
        return regions.values().stream().filter(r -> country.equals(r.getClaimantCountry()))
                .collect(Collectors.toSet());
    }

    // #endregion

    // #region Countries

    // **************************************************
    // Countries
    // **************************************************

    public Country createCountry(String name, Region region, Settlement capital, Citizen leader, CommandSender initiator) {

        if (!PreActionUtils.call(new CountryPreCreateEvent(name, region, capital, leader, initiator)))
            return null;

        if (leader != null && !UnitedLandsEconomyManager.instance().withdraw(leader.getUuid(),
                UnitedLandsConfig.get().economy().costs().country().createCosts(),
                BankRecordTransactionType.CREATION,
                "Country creation costs")) {
            if (initiator != null)
                United.messenger().send(initiator, "general-errors.transaction-failed");
            return null;
        }

        Country country = new Country();
        country.setUuid(UUID.randomUUID());
        country.setName(name);
        country.setWorld(region.getWorld());
        country.setCapital(capital);
        country.setFoundingTimestamp(System.currentTimeMillis());
        country.setSpawn(capital.getSpawn());
        country.setStrokeColor(UnitedLandsConfig.get().mapRendering().get("country-default").stroke());
        country.setFillColor(UnitedLandsConfig.get().mapRendering().get("country-default").fill());

        // Leader may be null if country is created via Admin command
        if (leader != null) {

            country.setFounder(leader.getOfflinePlayer());
            region.setAdministrator(leader);

            leader.addCountryRank("leader");
            leader.save();
        }

        country.addSettlement(capital);
        country.addRegion(region);

        region.setCountry(country);
        region.saveAndRender();

        capital.setCountry(country);
        capital.saveAndRender();

        UnitedLandsEconomyManager.instance().createAccount(country.getUuid(), country.getName());

        UnitedLandsDataManager.instance().createCountryDbData(country);

        return country;
    }

    public boolean removeCountry(Country country, CountryRemovalCause cause, CommandSender initiator) {

        if (!PreActionUtils.call(new CountryPreRemoveEvent(country, cause, initiator)))
            return false;

        for (var claimedRegion : getRegionClaimsOngoing(country))
            cancelRegionClaim(claimedRegion, false);

        for (var settlement : country.getSettlements()) {
            for (var settlementCitizen : settlement.getCitizens()) {
                settlementCitizen.removeCountryRanks();
                settlementCitizen.save();

                if (ChatChannelManager.instance().isInChannel(settlementCitizen.getPlayer(), "COUNTRY"))
                    ChatChannelManager.instance().switchChannel(settlementCitizen.getPlayer(), "GLOBAL", null);
            }
            settlement.removeCountry();
            settlement.saveAndRender();
        }
        for (var region : country.getRegions()) {

            region.removeCountry();
            region.saveAndRender();
        }

        UnitedLandsEconomyManager.instance().deleteAccount(country.getUuid());
        UnitedLandsDataManager.instance().removeCountryDbData(country, cause);

        United.messenger().broadcast("general-broadcasts.country-removed", country.getCleanName());
        return true;
    }

    public boolean mergeCountries(Country prevailing, Country merging, CommandSender initiator) {

        if (prevailing.equals(merging))
            return false;

        if (!PreActionUtils.call(new CountryPreRemoveEvent(merging, CountryRemovalCause.MERGE, initiator)))
            return false;

        var leader = prevailing.getLeader();

        for (var region : getRegions()) {
            if (merging.equals(region.getClaimPayer())) {
                region.setClaimPayment(prevailing, region.getClaimCost());
                region.save();
            }
        }

        for (var claimedRegion : getRegionClaimsOngoing(merging)) {
            if (prevailing.equals(claimedRegion.getCountry())) {
                cancelRegionClaim(claimedRegion, true);
            } else {
                claimedRegion.setClaimantCountry(prevailing);
                claimedRegion.saveAndRender();
            }
        }

        for (var region : new HashSet<>(merging.getRegions())) {
            if (prevailing.equals(region.getClaimantCountry()))
                cancelRegionClaim(region, true);

            var claimedTime = region.getClaimedTime();
            merging.removeRegion(region);
            region.setCountry(prevailing);
            region.setClaimedTime(claimedTime);
            region.removeAdministrator();
            region.setAdministrator(leader);
            prevailing.addRegion(region);
            region.saveAndRender();
        }

        for (var settlement : new HashSet<>(merging.getSettlements())) {
            for (var citizen : settlement.getCitizens()) {
                citizen.removeCountryRanks();
                citizen.save();
            }
            merging.removeSettlement(settlement);
            settlement.setCountry(prevailing);
            prevailing.addSettlement(settlement);
            settlement.saveAndRender();
        }

        for (var vassal : getCountryVassals(merging)) {
            if (vassal.equals(prevailing))
                vassal.removeOverlord();
            else
                vassal.setOverlord(prevailing);
            vassal.saveAndRender();
        }

        var whitelist = new HashSet<>(prevailing.getSettlementClaimWhitelist());
        whitelist.addAll(merging.getSettlementClaimWhitelist());
        prevailing.setSettlementClaimWhitelist(whitelist);

        prevailing.setBonusRegions(prevailing.getBonusRegions() + merging.getBonusRegions());

        var titles = new HashSet<>(prevailing.getClaimedTitles());
        titles.addAll(merging.getClaimedTitles());
        prevailing.setClaimedTitles(titles);

        var titleGraceStarts = new HashMap<>(prevailing.getTitleGraceStarts());
        merging.getTitleGraceStarts().forEach((title, start) -> titleGraceStarts.merge(title, start, Math::min));
        prevailing.setTitleGraceStarts(titleGraceStarts);

        var mergingBalance = UnitedLandsEconomyManager.instance().getBalance(merging.getUuid());
        if (mergingBalance.signum() > 0)
            UnitedLandsEconomyManager.instance().deposit(prevailing.getUuid(),
                    mergingBalance,
                    BankRecordTransactionType.SYSTEM,
                    "Merging of country bank of " + merging.getName());

        UnitedLandsEconomyManager.instance().deleteAccount(merging.getUuid());
        removeCountryDbData(merging, CountryRemovalCause.MERGE);

        prevailing.saveAndRender();
        PlayerCacheManager.instance().rebuildOnlinePlayerCaches();
        new CountryMergedEvent(prevailing, merging).callEvent();
        return true;
    }

    private void cancelRegionClaim(Region region, boolean refund) {
        region.clearClaim(refund);
        region.saveAndRender();
    }

    // Database operations

    public CompletableFuture<Boolean> createCountryDbDataAsync(Country country) {
        return databaseManager.getCountryService().createAsync(country);
    }


    public void createCountryDbData(Country country) {
        databaseManager.getCountryService().createAsync(country);
        registerCountry(country);
        new CountryCreatedEvent(country).callEvent();
    }

    public void saveCountry(Country country, boolean visualChange) {
        databaseManager.getCountryService().updateAsync(country);
        new CountryUpdatedEvent(country, visualChange).callEvent();
    }

    public void removeCountryDbData(Country country, CountryRemovalCause cause) {
        databaseManager.getCountryService().deleteAsync(country);
        unregisterCountry(country);
        new CountryRemovedEvent(country, cause).callEvent();
    }

    // Cache operations

    public void registerCountry(Country country) {
        countries.put(country.getUuid(), country);
    }

    public void unregisterCountry(Country country) {
        countries.remove(country.getUuid());
    }

    public Collection<Country> getCountries() {
        return countries.values();
    }

    public Collection<Country> getCountryVassals(Country country) {
        return countries.values().stream().filter(r -> country.equals(r.getOverlord())).collect(Collectors.toList());
    }

    public Country getCountry(String name) {
        return countries.values().stream().filter(r -> r.getName().equals(name)).findFirst().orElse(null);
    }

    public Country getCountry(UUID countryId) {
        return countryId == null ? null : countries.get(countryId);
    }

    public Country getCountry(Citizen citizen) {
        return citizen.getCountry();
    }

    public Country getCountry(Player player) {
        var citizen = getCitizen(player);
        if (citizen == null)
            return null;
        return citizen.getCountry();
    }

    public List<String> getCountryNames() {
        return countries.values().stream().map(Country::getName).collect(Collectors.toList());
    }

    public Set<Citizen> getCountryCitizens(Country country) {
        return settlements.values().stream().filter(s -> country.equals(s.getCountry()))
                .flatMap(s -> s.getCitizens().stream()).collect(Collectors.toSet());
    }

    // #endregion

    // #region Records

    // **************************************************
    // Bank Records
    // **************************************************

    public void createBankRecordDbData(BankRecord record) {
        databaseManager.getBankRecordService().createAsync(record);
    }

    public CompletableFuture<List<BankRecord>> getBankRecordsAsync(UUID objectId, long page, int pageSize) {
        return databaseManager.getBankRecordService().getRecordsAsync(objectId, page, pageSize);
    }

    public List<BankRecord> getBankRecords(BankRecordTransactionType type, long from, long to) {
        return awaitRead(databaseManager.getBankRecordService().getRecordsByTypeAsync(type, from, to),
                "bank records of type " + type);
    }

    // **************************************************
    // Playtime Records
    // **************************************************

    public void createPlaytimeRecordDbData(PlaytimeRecord record) {
        databaseManager.getPlaytimeRecordService().createAsync(record);
    }

    public List<PlaytimeRecord> getRecentPlaytimeRecords(int days) {
        return awaitRead(databaseManager.getPlaytimeRecordService().getForLastDaysAsync(days), "playtime records");
    }


    public List<PlaytimeRecord> getRecentPlaytimeRecords(UUID playerId, int days) {
        try {
            return databaseManager.getPlaytimeRecordService().getForLastDaysAsync(playerId, days).get();
        } catch (Exception ex) {
            United.logger().error("Could not retrieve playtime records for player " + playerId, "UnitedLands");
            return new ArrayList<>();
        }
    }

    // **************************************************
    // ULCINC Records
    // **************************************************

    public void createUlcincRecordDbData(ULCINCRecord record) {
        databaseManager.getUlcincService().createAsync(record);
    }

    public void createUlcincRecordDbData(Collection<ULCINCRecord> records) {
        databaseManager.getUlcincService().createAllAsync(records);
    }

    public List<ULCINCRecord> getRecentUlcincRecords(int days) {
        return awaitRead(databaseManager.getUlcincService().getForLastDaysAsync(days), "ULCINC records");
    }

    public Long getLatestUlcincTimestamp() {
        return awaitRead(databaseManager.getUlcincService().getLatestTimestampAsync(), "latest ULCINC timestamp")
                .orElse(null);
    }

    private <R> R awaitRead(CompletableFuture<R> read, String description) {
        try {
            return read.get();
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Reading " + description + " was interrupted.", ex);
        } catch (ExecutionException ex) {
            var cause = ex.getCause() instanceof CompletionException && ex.getCause().getCause() != null
                    ? ex.getCause().getCause()
                    : ex.getCause();
            throw new IllegalStateException("Could not read " + description + ": " + cause.getMessage(), cause);
        }
    }

    public CompletableFuture<ULCINCRecord> getLastUlcincRecordAsync(Country country) {
        return databaseManager.getUlcincService().getLastRecord(country).thenApply(record -> record.orElse(null));
    }

    // #endregion

    // #region Helpers

    // **************************************************
    // Helper classes
    // **************************************************

    public static class LRUCache<K, V> extends LinkedHashMap<K, V> {
        private final int capacity;

        public LRUCache(int capacity) {
            super(capacity, 0.75f, true);
            this.capacity = capacity;
        }

        @Override
        protected boolean removeEldestEntry(Map.Entry<K, V> eldest) {
            return size() > capacity;
        }
    }

    // #endregion

}
