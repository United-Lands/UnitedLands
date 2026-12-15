package org.unitedlands.unitedlands.classes;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.scheduler.BukkitTask;
import org.unitedlands.unitedlands.UnitedLands;
import org.unitedlands.unitedlands.classes.configs.UnitedLandsConfig;
import org.unitedlands.unitedlands.classes.events.region.RegionClaimedEvent;
import org.unitedlands.unitedlands.classes.metadata.DoubleMetaDataField;
import org.unitedlands.unitedlands.classes.metadata.StringMetaDataField;
import org.unitedlands.unitedlands.managers.TitleManager;
import org.unitedlands.unitedlands.managers.UnitedLandsDataManager;
import org.unitedlands.unitedlands.managers.UnitedLandsEconomyManager;
import org.unitedlands.unitedlands.utils.PolygonUtils;
import org.unitedlands.unitedlands.utils.SerializationUtils;
import org.unitedlands.utils.United;
import org.unitedlands.libs.ormlite.field.DataType;
import org.unitedlands.libs.ormlite.field.DatabaseField;

public class Region extends GeopolObject implements PermissionHolder {

    private static final String CLAIM_COST_KEY = "claim-cost";
    private static final String CLAIM_PAYER_KEY = "claim-payer";

    @DatabaseField(columnName = "default_name")
    private String defaultName;

    @DatabaseField(columnName = "island")
    protected boolean island;

    @DatabaseField(canBeNull = true, columnName = "home_chunk_x")
    private int homeChunkCoordinatesX;
    @DatabaseField(canBeNull = true, columnName = "home_chunk_z")
    private int homeChunkCoordinatesZ;
    @DatabaseField(canBeNull = true, columnName = "polygon_serialized", dataType = DataType.LONG_STRING)
    private String polygonSerialized;
    @DatabaseField(canBeNull = false, columnName = "area")
    private double area;
    @DatabaseField(canBeNull = true, columnName = "spawn_serialized")
    private String spawnSerialized;

    @DatabaseField(width = 36, columnName = "claimant_country_uuid")
    private UUID claimantCountryUuid;
    private transient Country claimantCountry;
    @DatabaseField(columnName = "claim_start_time", canBeNull = true)
    private Long claimStartTime;
    @DatabaseField(columnName = "claim_end_time", canBeNull = true)
    private Long claimEndTime;
    @DatabaseField(columnName = "claimed_time", canBeNull = true)
    private Long claimedTime;

    @DatabaseField(width = 36, columnName = "country_uuid")
    private UUID countryUuid;

    @DatabaseField(width = 36, columnName = "administrator_uuid")
    private UUID administratorUuid;
    @DatabaseField(width = 128, columnName = "administrator_title")
    private String administratorTitle;

    @DatabaseField(canBeNull = true, dataType = DataType.LONG_STRING, columnName = "trust_list_serialized")
    private String trustListSerialized;
    private transient Set<Citizen> trustList;

    @DatabaseField(canBeNull = false, columnName = "break_permissions")
    private int breakPermissions = LocationMembership.OWNER | LocationMembership.TRUSTED;
    @DatabaseField(canBeNull = false, columnName = "place_permissions")
    private int placePermissions = LocationMembership.OWNER | LocationMembership.TRUSTED;
    @DatabaseField(canBeNull = false, columnName = "container_permissions")
    private int containerPermissions = LocationMembership.OWNER | LocationMembership.TRUSTED;
    @DatabaseField(canBeNull = false, columnName = "switch_permissions")
    private int switchPermissions = LocationMembership.OWNER | LocationMembership.TRUSTED;
    @DatabaseField(canBeNull = false, columnName = "block_use_permissions")
    private int blockUsePermissions = LocationMembership.OWNER | LocationMembership.TRUSTED;
    @DatabaseField(canBeNull = false, columnName = "interact_permissions")
    private int interactPermissions = LocationMembership.OWNER | LocationMembership.TRUSTED;

    @DatabaseField(columnName = "allow_pvp", canBeNull = false)
    private boolean allowPvp = true;
    @DatabaseField(columnName = "allow_monsters", canBeNull = false)
    private boolean allowMonsters = true;
    @DatabaseField(columnName = "allow_animals", canBeNull = false)
    private boolean allowAnimals = true;
    @DatabaseField(columnName = "allow_fire", canBeNull = false)
    private boolean allowFire = true;
    @DatabaseField(columnName = "allow_explosions", canBeNull = false)
    private boolean allowExplosions = true;

    @DatabaseField(columnName = "debug_stroke_color", canBeNull = true)
    private int debugStrokeColor;
    @DatabaseField(columnName = "debug_fill_color", canBeNull = true)
    private int debugFillColor;

    private transient Coordinates homeChunkCoordinates;
    private transient Location spawn;
    private transient Country country;
    private transient Citizen administrator;

    private transient double minX, minZ, maxX, maxZ;

    private transient Set<Settlement> settlements = new HashSet<>();
    // private transient Set<RegionChunk> chunks = new HashSet<>();

    private BukkitTask claimTask;

    public Region() {

    }

    public String getDefaultName() {
        return defaultName;
    }

    public void setDefaultName(String defaultName) {
        this.defaultName = defaultName;
    }

    public boolean isIsland() {
        return island;
    }

    public void setIsland(boolean island) {
        this.island = island;
    }

    public int getHomeChunkCoordinatesX() {
        return homeChunkCoordinatesX;
    }

    public void setHomeChunkCoordinatesX(int homeChunkCoordinatedX) {
        this.homeChunkCoordinatesX = homeChunkCoordinatedX;
    }

    public int getHomeChunkCoordinatesZ() {
        return homeChunkCoordinatesZ;
    }

    public void setHomeChunkCoordinatesZ(int homeChunkCoordinatesZ) {
        this.homeChunkCoordinatesZ = homeChunkCoordinatesZ;
    }

    public String getSpawnSerialized() {
        return spawnSerialized;
    }

    public void setSpawnSerialized(String spawnSerialized) {
        this.spawnSerialized = spawnSerialized;
    }

    public void setSpawn(Location location) {
        this.spawn = location;
        this.spawnSerialized = SerializationUtils.serializeLocation(location);
    }

    public Location getSpawn() {
        if (spawn == null && spawnSerialized != null)
            this.spawn = SerializationUtils.deserializeLocation(spawnSerialized);
        return spawn;
    }

    public String getPolygonSerialized() {
        return polygonSerialized;
    }

    public void setPolygonSerialized(String polygonSerialized) {
        this.polygonSerialized = polygonSerialized;
    }

    public void setPolygon(double[] points) {
        this.polygonSerialized = Arrays.stream(points).mapToObj(String::valueOf).collect(Collectors.joining(";"));
        calculateBounds(points);
    }

    public double[] getPolygon() {
        if (this.polygonSerialized == null)
            return null;
        return Arrays.stream(this.polygonSerialized.split(";")).mapToDouble(Double::parseDouble).toArray();
    }

    public double getArea() {
        return area;
    }

    public void setArea(double area) {
        this.area = area;
    }

    public void calculateBounds() {
        calculateBounds(getPolygon());
    }

    public void calculateBounds(double[] points) {

        this.minX = Double.POSITIVE_INFINITY;
        this.minZ = Double.POSITIVE_INFINITY;
        this.maxX = Double.NEGATIVE_INFINITY;
        this.maxZ = Double.NEGATIVE_INFINITY;

        for (int x = 0; x <= points.length - 2; x += 2) {
            if (points[x] < this.minX)
                this.minX = points[x];
            if (points[x] > this.maxX)
                this.maxX = points[x];
        }
        for (int z = 1; z <= points.length - 1; z += 2) {
            if (points[z] < this.minZ)
                this.minZ = points[z];
            if (points[z] > this.maxZ)
                this.maxZ = points[z];
        }
    }

    public void setHomeChunkCoordinates(Coordinates coordinates) {
        this.homeChunkCoordinates = coordinates;
        this.homeChunkCoordinatesX = coordinates.getX();
        this.homeChunkCoordinatesZ = coordinates.getZ();
    }

    public Coordinates getHomeChunkCoordinates() {
        if (this.homeChunkCoordinates == null)
            homeChunkCoordinates = new Coordinates(this.homeChunkCoordinatesX, this.homeChunkCoordinatesZ, this.worldName);
        return homeChunkCoordinates;
    }

    public UUID getClaimantCountryId() {
        return claimantCountryUuid;
    }

    public void setClaimantCountry(Country country) {
        this.claimantCountry = country;
        this.claimantCountryUuid = country.getUuid();
    }

    public Country getClaimantCountry() {
        if (this.claimantCountry == null && this.claimantCountryUuid != null)
            claimantCountry = UnitedLandsDataManager.instance().getCountry(claimantCountryUuid);
        return claimantCountry;
    }

    public void removeClaimantCountry() {
        this.claimantCountry = null;
        this.claimantCountryUuid = null;
    }

    public Long getClaimStartTime() {
        return claimStartTime;
    }

    public void setClaimStartTime(Long claimStartTime) {
        this.claimStartTime = claimStartTime;
    }

    public Long getClaimEndTime() {
        return claimEndTime;
    }

    public void setClaimEndTime(Long claimEndTime) {
        this.claimEndTime = claimEndTime;
    }

    public Long getClaimedTime() {
        return claimedTime;
    }

    public void setClaimedTime(Long claimedTime) {
        this.claimedTime = claimedTime;
    }

    public void setCountry(Country country) {
        if (this.countryUuid != null && !this.countryUuid.equals(country.getUuid()))
            setTrustList(new HashSet<>());
        this.country = country;
        this.countryUuid = country.getUuid();
        this.claimedTime = System.currentTimeMillis();
    }

    public Country getCountry() {
        if (this.country == null && this.countryUuid != null)
            country = UnitedLandsDataManager.instance().getCountry(countryUuid);
        return country;
    }

    public void removeCountry() {
        this.country = null;
        this.countryUuid = null;
        this.claimedTime = null;
        this.name = this.defaultName;
        removeAdministrator();
        setTrustList(new HashSet<>());
    }

    public void setAdministrator(Citizen citizen) {
        if (citizen == null)
            return;
        this.administrator = citizen;
        this.administratorUuid = citizen.getUuid();
    }

    public Citizen getAdministrator() {
        if (this.administrator == null && this.administratorUuid != null)
            administrator = UnitedLandsDataManager.instance().getCitizen(administratorUuid);
        return administrator;
    }

    public void removeAdministrator() {
        this.administrator = null;
        this.administratorUuid = null;
    }

    public void addTrusted(Citizen citizen) {
        var t = new HashSet<>(getTrustList());
        t.add(citizen);
        setTrustList(t);
    }

    public void removeTrusted(Citizen citizen) {
        var t = new HashSet<>(getTrustList());
        t.remove(citizen);
        setTrustList(t);
    }

    public Set<Citizen> getTrustList() {
        if (trustList == null) {
            trustList = SerializationUtils.deserializeUuidListToSet(trustListSerialized,
                    UnitedLandsDataManager.instance()::getCitizen);
        }
        return trustList;
    }

    public void setTrustList(Set<Citizen> trustList) {
        this.trustList = trustList;
        this.trustListSerialized = SerializationUtils.serializeIdentifiableList(trustList);
    }

    public boolean hasTrusted(Citizen citizen) {
        return getTrustList().contains(citizen);
    }

    public String getAdministratorTitle() {
        return administratorTitle;
    }

    public void setAdministratorTitle(String administratorTitle) {
        this.administratorTitle = administratorTitle;
    }

    public boolean hasCountry() {
        return getCountry() != null;
    }

    public Set<Settlement> getSettlements() {
        return this.settlements;
    }

    public Set<Settlement> getSettlements(Country country) {
        return this.settlements.stream().filter(s -> country.equals(s.getCountry())).collect(Collectors.toSet());
    }

    public void addSettlement(Settlement settlement) {
        settlements.add(settlement);
    }

    public void removeSettlement(Settlement settlement) {
        settlements.remove(settlement);
    }

    @Override
    public int getBreakPermissions() {
        return breakPermissions;
    }

    @Override
    public int getPlacePermissions() {
        return placePermissions;
    }

    @Override
    public int getContainerPermissions() {
        return containerPermissions;
    }

    @Override
    public int getSwitchPermissions() {
        return switchPermissions;
    }

    @Override
    public int getBlockUsePermissions() {
        return blockUsePermissions;
    }

    @Override
    public int getInteractPermissions() {
        return interactPermissions;
    }

    public void setBreakPermissions(int breakPermissions) {
        this.breakPermissions = breakPermissions;
    }

    public void setPlacePermissions(int placePermissions) {
        this.placePermissions = placePermissions;
    }

    public void setContainerPermissions(int containerPermissions) {
        this.containerPermissions = containerPermissions;
    }

    public void setSwitchPermissions(int switchPermissions) {
        this.switchPermissions = switchPermissions;
    }

    public void setBlockUsePermissions(int blockUsePermissions) {
        this.blockUsePermissions = blockUsePermissions;
    }

    public void setInteractPermissions(int interactPermissions) {
        this.interactPermissions = interactPermissions;
    }

    public boolean allowPvp() {
        return allowPvp;
    }

    public void setAllowPvp(boolean allowPvp) {
        this.allowPvp = allowPvp;
    }

    public boolean allowMonsters() {
        return allowMonsters;
    }

    public void setAllowMonsters(boolean allowMonsters) {
        this.allowMonsters = allowMonsters;
    }

    public boolean allowAnimals() {
        return allowAnimals;
    }

    public void setAllowAnimals(boolean allowAnimals) {
        this.allowAnimals = allowAnimals;
    }

    public boolean allowFire() {
        return allowFire;
    }

    public void setAllowFire(boolean allowFire) {
        this.allowFire = allowFire;
    }

    public boolean allowExplosions() {
        return allowExplosions;
    }

    public void setAllowExplosions(boolean allowExplosions) {
        this.allowExplosions = allowExplosions;
    }

    public Integer getFillColor() {
        if (hasCountry())
            return country.getFillColor();
        return UnitedLandsConfig.get().mapRendering().get("region-default").fill();
    }

    public Integer getStrokeColor() {
        if (hasCountry())
            return country.getStrokeColor();
        return UnitedLandsConfig.get().mapRendering().get("region-default").stroke();
    }

    public int getDebugStrokeColor() {
        return debugStrokeColor;
    }

    public void setDebugStrokeColor(int debugStrokeColor) {
        this.debugStrokeColor = debugStrokeColor;
    }

    public int getDebugFillColor() {
        return debugFillColor;
    }

    public void setDebugFillColor(int debugFillColor) {
        this.debugFillColor = debugFillColor;
    }

    public double getMaxZ() {
        return maxZ;
    }

    public double getMaxX() {
        return maxX;
    }

    public double getMinZ() {
        return minZ;
    }

    public double getMinX() {
        return minX;
    }

    public boolean isPointInRegion(double px, double py) {
        var regionPolygon = getPolygon();
        if (regionPolygon == null)
            return false;

        return PolygonUtils.isPointInPolygon(regionPolygon, px, py);
    }

    @Override 
    public void save() {
        UnitedLandsDataManager.instance().saveRegion(this, false);
    }

    @Override
    public void saveAndRender() {
        UnitedLandsDataManager.instance().saveRegion(this, true);
    }

    public void startClaimTask() {
        cancelClaimTask();

        // Minimum delay of 5 seconds in case claimEndTime would have been during a
        // server downtime (i.e. give some time to let other things finish loading
        // before executing the region claim)

        var milliDelay = claimEndTime - System.currentTimeMillis();
        var delay = Math.max(100, milliDelay / 1000 * 20);

        claimTask = Bukkit.getScheduler().runTaskLater(UnitedLands.instance(), () -> {

            claimTask = null;

            var claimant = getClaimantCountry();
            if (claimant == null || UnitedLandsDataManager.instance().getCountry(claimant.getUuid()) != claimant) {
                clearClaim(false);
                this.saveAndRender();
                return;
            }

            if (hasCountry()) {
                var owner = getCountry();
                clearClaim(true);
                this.saveAndRender();
                United.logger().warning("Claim of " + claimant.getName() + " on region " + getName()
                        + " ended without a transfer because the region already belongs to " + owner.getName() + ".",
                        "UnitedLands");
                if (!owner.equals(claimant))
                    United.messenger().broadcast("player.country.claim.cancelled-broadcast", claimant.getCleanName(),
                            getCleanName(), owner.getCleanName());
                return;
            }

            setCountry(claimant);
            setAdministrator(claimant.getLeader());
            claimant.addRegion(this);

            clearClaim(false);

            this.saveAndRender();

            getCountry().saveAndRender();

            TitleManager.instance().checkTitleRequirements(claimant, false);

            RegionClaimedEvent claimedEvent = new RegionClaimedEvent(this, country);
            claimedEvent.callEvent();
        }, delay);
    }

    public void cancelClaimTask() {
        if (claimTask != null) {
            claimTask.cancel();
            claimTask = null;
        }
    }

    public void setClaimPayment(Country payer, double cost) {
        if (payer == null || cost <= 0) {
            clearClaimPayment();
            return;
        }
        addMetadata(new DoubleMetaDataField(CLAIM_COST_KEY, cost));
        addMetadata(new StringMetaDataField(CLAIM_PAYER_KEY, payer.getUuid().toString()));
    }

    public void clearClaimPayment() {
        removeMetadata(CLAIM_COST_KEY);
        removeMetadata(CLAIM_PAYER_KEY);
    }

    public double getClaimCost() {
        var field = getMetadata(CLAIM_COST_KEY);
        if (field != null && field.getValue() instanceof Number cost)
            return cost.doubleValue();
        return 0d;
    }

    public Country getClaimPayer() {
        var field = getMetadata(CLAIM_PAYER_KEY);
        if (field == null || !(field.getValue() instanceof String payerId))
            return null;
        try {
            return UnitedLandsDataManager.instance().getCountry(UUID.fromString(payerId));
        } catch (IllegalArgumentException ex) {
            return null;
        }
    }

    public void clearClaim(boolean refund) {
        var claimant = getClaimantCountry();
        var cost = getClaimCost();

        cancelClaimTask();
        removeClaimantCountry();
        setClaimStartTime(null);
        setClaimEndTime(null);
        clearClaimPayment();

        if (refund)
            refundClaim(claimant, cost);
    }

    public boolean refundClaimPayment() {
        var payer = getClaimPayer();
        var cost = getClaimCost();
        clearClaimPayment();
        return refundClaim(payer, cost);
    }

    private boolean refundClaim(Country country, double cost) {
        if (country == null || cost <= 0
                || UnitedLandsDataManager.instance().getCountry(country.getUuid()) != country)
            return false;

        if (!UnitedLandsEconomyManager.instance().deposit(country.getUuid(), cost, BankRecordTransactionType.CLAIM,
                "Refund: claim of region " + getCleanName())) {
            United.logger().error("Could not refund " + cost + " to " + country.getName() + " for the claim of region "
                    + getName() + ".", "UnitedLands");
            return false;
        }
        United.messenger().send(country.getOnlinePlayers(), "player.country.claim.refunded",
                UnitedLandsEconomyManager.instance().format(cost), getCleanName());
        return true;
    }

}
