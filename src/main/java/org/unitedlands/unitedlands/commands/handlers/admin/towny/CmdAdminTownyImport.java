package org.unitedlands.unitedlands.commands.handlers.admin.towny;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Collectors;

import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.command.CommandSender;
import org.unitedlands.annotations.UnitedSubCommand;
import org.unitedlands.economy.managers.BankAccountManager;
import org.unitedlands.registrars.command.UnitedCommandExecutor;
import org.unitedlands.unitedlands.classes.Citizen;
import org.unitedlands.unitedlands.classes.Coordinates;
import org.unitedlands.unitedlands.classes.Country;
import org.unitedlands.unitedlands.classes.LocationMembership;
import org.unitedlands.unitedlands.classes.Settlement;
import org.unitedlands.unitedlands.classes.SettlementChunk;
import org.unitedlands.unitedlands.classes.interfaces.MetadataHolder;
import org.unitedlands.unitedlands.classes.metadata.BooleanMetaDataField;
import org.unitedlands.unitedlands.classes.metadata.DoubleMetaDataField;
import org.unitedlands.unitedlands.classes.metadata.IntegerMetaDataField;
import org.unitedlands.unitedlands.classes.metadata.LocationMetaDataField;
import org.unitedlands.unitedlands.classes.metadata.LongMetaDataField;
import org.unitedlands.unitedlands.classes.metadata.StringMetaDataField;
import org.unitedlands.unitedlands.integrations.map.MapGeometry;
import org.unitedlands.unitedlands.integrations.map.MapGeometry.ChunkCluster;
import org.unitedlands.unitedlands.managers.UnitedLandsEconomyManager;
import org.unitedlands.unitedlands.managers.IntegrationManager;
import org.unitedlands.unitedlands.managers.PermissionManager;
import org.unitedlands.unitedlands.managers.UnitedLandsDataManager;
import org.unitedlands.unitedlands.utils.CoordinateUtils;
import org.unitedlands.unitedlands.utils.TagUtils;
import org.unitedlands.utils.United;

import com.palmergames.bukkit.towny.TownyAPI;
import com.palmergames.bukkit.towny.object.Nation;
import com.palmergames.bukkit.towny.object.Resident;
import com.palmergames.bukkit.towny.object.Town;
import com.palmergames.bukkit.towny.object.TownBlock;
import com.palmergames.bukkit.towny.object.TownyPermission;
import com.palmergames.bukkit.towny.object.TownyPermission.ActionType;
import com.palmergames.bukkit.towny.object.metadata.BooleanDataField;
import com.palmergames.bukkit.towny.object.metadata.CustomDataField;
import com.palmergames.bukkit.towny.object.metadata.DecimalDataField;
import com.palmergames.bukkit.towny.object.metadata.IntegerDataField;
import com.palmergames.bukkit.towny.object.metadata.LocationDataField;
import com.palmergames.bukkit.towny.object.metadata.LongDataField;

@UnitedSubCommand(parent = CmdAdminTowny.class, name = "import", description = "Admin towny import", usage = "/ula towny import [town] [--removeOutposts]", requirePlugins = "Towny")
public class CmdAdminTownyImport implements UnitedCommandExecutor {

    private static final String REMOVE_OUTPOSTS_FLAG = "--removeOutposts";

    @Override
    public List<String> handleTab(CommandSender sender, String[] args) {
        if (args.length == 1) {
            List<String> options = new ArrayList<>(IntegrationManager.instance().getTownyProvider().getTownNames());
            options.add(REMOVE_OUTPOSTS_FLAG);
            return options;
        }
        if (args.length == 2 && !args[0].equalsIgnoreCase(REMOVE_OUTPOSTS_FLAG))
            return List.of(REMOVE_OUTPOSTS_FLAG);
        return null;
    }

    @Override
    public void handleCommand(CommandSender sender, String[] rawArgs) {

        var removeOutposts = Arrays.stream(rawArgs).anyMatch(a -> a.equalsIgnoreCase(REMOVE_OUTPOSTS_FLAG));
        var args = Arrays.stream(rawArgs).filter(a -> !a.equalsIgnoreCase(REMOVE_OUTPOSTS_FLAG))
                .toArray(String[]::new);

        if (args.length > 1) {
            sendUsage(sender);
            return;
        }

        if (args.length == 1) {
            var town = IntegrationManager.instance().getTownyProvider().getTown(args[0]);
            if (town == null)
                return;

            List<String> outpostRemovalLog = new ArrayList<>();
            Set<Citizen> changedCitizens = new LinkedHashSet<>();

            var citizenFuture = importResidents(collectTownResidents(town));
            var settlementFuture = importTown(sender, town, removeOutposts, changedCitizens, outpostRemovalLog);
            var citizenUpdateFuture = updateCitizens(changedCitizens);

            CompletableFuture.allOf(citizenFuture, settlementFuture, citizenUpdateFuture)
                    .thenRun(() -> {
                        for (var line : outpostRemovalLog)
                            United.logger().warning(line);
                    })
                    .thenRun(() -> United.messenger().send(sender, "admin.towny.import.finished"));

        } else {

            // Import everything

            var citizenFuture = importResidents(IntegrationManager.instance().getTownyProvider().getResidents());

            United.logger().info(
                    "---------------------------------------------------------------------- Finished resident import, proceeding to towns...");

            var towns = IntegrationManager.instance().getTownyProvider().getTowns();
            List<String> outpostRemovalLog = new ArrayList<>();
            Set<Citizen> changedCitizens = new LinkedHashSet<>();

            List<CompletableFuture<?>> settlementFutures = new ArrayList<>();
            settlementFutures.add(citizenFuture);
            for (Town town : towns) {
                var spawnLocation = town.getSpawnOrNull();
                if (spawnLocation == null)
                    continue;
                settlementFutures.add(importTown(sender, town, removeOutposts, changedCitizens, outpostRemovalLog));
            }
            settlementFutures.add(updateCitizens(changedCitizens));

            CompletableFuture.allOf(settlementFutures.toArray(new CompletableFuture[0])).join();

            for (var line : outpostRemovalLog)
                United.logger().warning(line);

            United.logger().info(
                    "---------------------------------------------------------------------- Finished town import, proceeding to nations...");

            var nations = IntegrationManager.instance().getTownyProvider().getNations();
            List<CompletableFuture<Void>> nationFutures = new ArrayList<>();
            for (var nation : nations) {
                nationFutures.add(importCountry(sender, nation));
            }

            CompletableFuture.allOf(nationFutures.toArray(new CompletableFuture[0])).join();

            United.logger().info(
                    "---------------------------------------------------------------------- Finished nation import, assiging regions...");

            var regions = UnitedLandsDataManager.instance().getRegions();

            // Assign regions to countries based on the oldest Towny nation town in each
            // region
            for (var region : regions) {

                if (region.getSettlements().size() == 0) {
                    United.logger().info("Region " + region.getName() + " has no settlements, skipping.");
                    continue;
                }

                Town oldestTownyNationTown = null;
                for (var settlement : region.getSettlements()) {
                    var townyTown = TownyAPI.getInstance().getTown(settlement.getUuid());
                    if (!townyTown.hasNation())
                        continue;

                    if (oldestTownyNationTown == null) {
                        oldestTownyNationTown = townyTown;
                        continue;
                    }

                    if (townyTown.getRegistered() < oldestTownyNationTown.getRegistered()) {
                        oldestTownyNationTown = townyTown;
                    }
                }

                if (oldestTownyNationTown == null) {
                    United.logger().info("Region " + region.getName() + " has no nation towns, skipping.");
                    continue;
                }

                var country = UnitedLandsDataManager.instance()
                        .getCountry(oldestTownyNationTown.getNationOrNull().getUUID());
                if (country == null) {
                    United.logger().error("Found unimported nation UUID for " + oldestTownyNationTown.getName()
                            + " (country UUID " + oldestTownyNationTown.getNationOrNull().getUUID() + "), skipping.");
                    continue;
                }

                region.setCountry(country);
                region.save();
                country.addRegion(region);
                country.save();

                United.logger().info("Assigned region " + region.getName() + " to country " + country.getName()
                        + " based on age of " + oldestTownyNationTown.getName() + ".");

            }

            United.logger().info(
                    "---------------------------------------------------------------------- Finished region asssigments, setting settlement countries...");

            for (var settlement : UnitedLandsDataManager.instance().getSettlements()) {

                if (!settlement.hasRegion())
                    continue;

                var region = settlement.getRegion();

                if (!region.hasCountry())
                    continue;

                var country = region.getCountry();

                var townyTown = TownyAPI.getInstance().getTown(settlement.getUuid());
                if (townyTown == null) {
                    United.logger().error("Invalid towny town: " + settlement.getName());
                    continue;
                }

                if (!townyTown.hasNation())
                    continue;

                if (townyTown.getNationOrNull().getUUID().equals(country.getUuid())) {

                    settlement.setCountry(country);
                    settlement.save();

                    country.addSettlement(settlement);
                    if (townyTown.isCapital()) {
                        country.setCapital(settlement);
                    }
                    country.save();

                    United.logger().info("Assigned settlement " + settlement.getName() + " to country "
                            + country.getName() + (townyTown.isCapital() ? " as capital " : "") + ".");

                }

            }

            United.logger().info(
                    "---------------------------------------------------------------------- Finished setting settlement countries, starting rendering...");

            var renderer = IntegrationManager.instance().getMapRenderer();
            renderer.setDebugMode(false);
            renderer.addSettlementsToRenderQueue(UnitedLandsDataManager.instance().getSettlements());
            renderer.addRegionsToRenderQueue(UnitedLandsDataManager.instance().getRegions());
            renderer.addCountriesToRenderQueue(UnitedLandsDataManager.instance().getCountries());

            United.messenger().send(sender, "admin.towny.import.finished");
        }

    }

    private Set<Resident> collectTownResidents(Town town) {
        Set<Resident> residents = new LinkedHashSet<>(town.getResidents());
        residents.addAll(town.getTrustedResidents());
        for (var plot : town.getTownBlocks()) {
            if (plot.hasResident())
                residents.add(plot.getResidentOrNull());
            residents.addAll(plot.getTrustedResidents());
        }
        return residents;
    }

    private CompletableFuture<Integer> importResidents(Collection<Resident> residents) {
        List<Citizen> newCitizens = new ArrayList<>();
        for (var resident : residents) {
            if (resident == null || UnitedLandsDataManager.instance().getCitizen(resident.getUUID()) != null)
                continue;

            var citizen = new Citizen();
            citizen.setUuid(resident.getUUID());
            citizen.setName(resident.getName());
            citizen.setJoined(resident.getRegistered());
            citizen.setLastLogon(resident.getLastOnline());
            convertTownyMetaData(resident.getMetadata(), citizen);

            UnitedLandsDataManager.instance().registerCitizen(citizen);
            newCitizens.add(citizen);
        }

        United.logger().info("Importing " + newCitizens.size() + " of " + residents.size()
                + " Towny residents as citizens.");

        if (newCitizens.isEmpty())
            return CompletableFuture.completedFuture(0);

        return UnitedLandsDataManager.instance().getDatabaseManager().getCitizenService()
                .createAllAsync(newCitizens);
    }

    private CompletableFuture<Integer> updateCitizens(Set<Citizen> citizens) {
        if (citizens.isEmpty())
            return CompletableFuture.completedFuture(0);

        return UnitedLandsDataManager.instance().getDatabaseManager().getCitizenService()
                .updateAllAsync(citizens);
    }

    private Citizen getImportedCitizen(Resident resident, Town town, String role) {
        var citizen = UnitedLandsDataManager.instance().getCitizen(resident.getUUID());
        if (citizen == null)
            United.logger().warning("No citizen found for resident " + resident.getName() + " (" + role + " in "
                    + town.getName() + "), skipping.");
        return citizen;
    }

    private CompletableFuture<Void> importTown(CommandSender sender, Town town, boolean removeOutposts,
            Set<Citizen> changedCitizens, List<String> outpostRemovalLog) {

        if (UnitedLandsDataManager.instance().getSettlement(town.getUUID()) != null) {
            United.logger().info("Settlement " + town.getName() + " is already imported, skipping.");
            return CompletableFuture.completedFuture(null);
        }

        var settlement = new Settlement();
        settlement.setUuid(town.getUUID());
        settlement.setName(town.getName());
        settlement.setFoundingTimestamp(town.getRegistered());

        var founder = town.getFounder();
        if (founder != null) {
            var foundingPlayer = Bukkit.getOfflinePlayer(founder);
            settlement.setFounder(foundingPlayer);
        }

        if (!town.getBoard().equalsIgnoreCase("/town set board [msg]"))
            settlement.setTownBoard(town.getBoard());

        if (town.hasTag())
            settlement.setTag(TagUtils.format(town.getTag()));

        try {
            var spawnLocation = town.getSpawn();

            var homeChunkCoord = CoordinateUtils.locationToChunkCoordinates(spawnLocation);
            settlement.setHomeChunkCoordinates(homeChunkCoord);
            settlement.setSpawn(spawnLocation);
            settlement.setVisitorSpawn(spawnLocation);
            settlement.setWorld(spawnLocation.getWorld());

            var plots = removeOutposts ? discardOutposts(town, town.getTownBlocks(), homeChunkCoord, outpostRemovalLog)
                    : town.getTownBlocks();

            var region = UnitedLandsDataManager.instance()
                    .getRegion(CoordinateUtils.locationToChunkCenterCoordinates(spawnLocation));
            if (region != null) {
                region.addSettlement(settlement);
                settlement.setRegion(region);
            }

            for (var resident : town.getTrustedResidents()) {
                var citizen = getImportedCitizen(resident, town, "trusted resident");
                if (citizen != null)
                    settlement.addTrusted(citizen);
            }

            if (!town.getTrustedTowns().isEmpty())
                United.logger().warning("Town " + town.getName() + " trusts " + town.getTrustedTowns().size()
                        + " other town(s). Town trust has no UnitedLands equivalent and was not imported.");

            for (var plot : plots) {
                var chunk = convertTownBlockToSettlementChunk(town, plot);

                chunk.setSettlement(settlement);
                chunk.setChunkType(convertTownBlockType(settlement, plot));
                settlement.addChunk(chunk);

                if (plot.hasResident()) {
                    var owner = getImportedCitizen(plot.getResidentOrNull(), town, "owner of plot "
                            + plot.getX() + "/" + plot.getZ());
                    if (owner != null)
                        chunk.setOwner(owner);
                }

                for (var resident : plot.getTrustedResidents()) {
                    var citizen = getImportedCitizen(resident, town, "trusted resident of plot "
                            + plot.getX() + "/" + plot.getZ());
                    if (citizen != null)
                        chunk.addTrusted(citizen);
                }
            }

            var townPerms = town.getPermissions();
            var placePerms = getMembershipFlags(townPerms, ActionType.BUILD);
            var breakPerms = getMembershipFlags(townPerms, ActionType.DESTROY);
            var switchPerms = getMembershipFlags(townPerms, ActionType.SWITCH);
            var blockUsePerms = getMembershipFlags(townPerms, ActionType.ITEM_USE);

            settlement.setPlacePermissions(placePerms);
            settlement.setBreakPermissions(breakPerms);
            settlement.setSwitchPermissions(switchPerms);
            settlement.setInteractPermissions(switchPerms);
            settlement.setContainerPermissions(switchPerms);
            settlement.setBlockUsePermissions(blockUsePerms);

            // Metadata
            convertTownyMetaData(town.getMetadata(), settlement);

            // Workaround for CMI UUID chaos
            // Check if there is an imported account for the settlement
            var accountHolder = BankAccountManager.instance().getBankAccountHolder(town.getUUID());
            if (accountHolder == null) {
                United.logger()
                        .warning("No imported bank account found for " + settlement.getName() + ", attempting fix...");

                accountHolder = BankAccountManager.instance().getBankAccountHolder(settlement.getName());
                if (accountHolder == null) {
                    United.logger()
                            .warning("Could not find named account for " + settlement.getName() + ", fix impossible.");
                } else {
                    var balance = accountHolder.getAccount().getBalance();
                    BankAccountManager.instance().remove(accountHolder.getUuid());
                    United.logger().warning(
                            "Removed faulty bank account of " + settlement.getName() + ", adding new account...");
                    BankAccountManager.instance().deposit(settlement.getUuid(), settlement.getName(), balance, null,
                            null);
                    United.logger().warning("New account created for " + settlement.getName() + ".");
                }

            }

            for (var resident : town.getResidents()) {
                var citizen = getImportedCitizen(resident, town, "resident");
                if (citizen == null)
                    continue;

                if (citizen.hasSettlement() && !citizen.getSettlement().getUuid().equals(settlement.getUuid())) {
                    United.logger().warning("Citizen " + citizen.getName() + " already belongs to settlement "
                            + citizen.getSettlement().getName() + ", not adding them to " + settlement.getName() + ".");
                    continue;
                }

                citizen.setSettlement(settlement);
                settlement.addCitizen(citizen);
                if (resident.isMayor())
                    citizen.addSettlementRank("mayor");
                changedCitizens.add(citizen);
            }

            return UnitedLandsDataManager.instance().createSettlementDbDataAsync(settlement).thenRun(() -> {

                if (!UnitedLandsEconomyManager.instance().hasAccount(settlement.getUuid())) {
                    United.logger().warning("Could not find imported CMI account!");
                }

                UnitedLandsDataManager.instance().registerSettlement(settlement);

                United.messenger().send(sender, "admin.towny.import.success-settlement", settlement.getName(),
                        plots.size() + "");
            });

        } catch (Exception ex) {
            United.messenger().send(sender, "admin.towny.import.error", ex.getMessage());
            return CompletableFuture.failedFuture(ex);
        }
    }

    private CompletableFuture<Void> importCountry(CommandSender sender, Nation nation) {

        var country = UnitedLandsDataManager.instance().getCountry(nation.getUUID());
        if (country != null) {
            United.logger().info("Country " + nation.getName() + " is already imported, skipping.");
            return CompletableFuture.completedFuture(null);
        }

        World nationWorld = null;
        if (nation.getSpawnOrNull() == null) {
            // Fallback for nations without spawn
            if (nation.getTowns().size() == 0) {
                United.logger().info("Country " + nation.getName() + " does not have a spawn or any towns, skipping.");
                return CompletableFuture.completedFuture(null);
            }
            var anyTownWithHomeBlock = nation.getTowns().stream().filter(t -> t.getHomeBlockOrNull() != null).findAny()
                    .orElse(null);
            if (anyTownWithHomeBlock == null) {
                United.logger()
                        .info("Country " + nation.getName() + " does not have a town with a home block, skipping.");
                return CompletableFuture.completedFuture(null);
            }
            nationWorld = anyTownWithHomeBlock.getHomeBlockOrNull().getWorld().getBukkitWorld();
        } else {
            nationWorld = nation.getSpawnOrNull().getWorld();
        }

        // Check if the country's capital town exists and if the settlement is in a
        // region.
        var capital = UnitedLandsDataManager.instance().getSettlement(nation.getCapital().getUUID());
        if (capital == null || !capital.hasRegion()) {
            United.logger().warning("Country " + nation.getName() + " does not have a valid capital, skipping.");
            return CompletableFuture.completedFuture(null);
        }

        country = new Country();
        country.setUuid(nation.getUUID());
        country.setName(nation.getName());
        country.setFoundingTimestamp(nation.getRegistered());

        if (!nation.getBoard().equalsIgnoreCase("/nation set board [msg]"))
            country.setBoard(nation.getBoard());

        if (nation.hasTag())
            country.setTag(TagUtils.format(nation.getTag()));
        country.setWorld(nationWorld);

        country.setStrokeColor(nation.getMapColorHexCode());
        country.setFillColor(nation.getMapColorHexCode() + "20");

        convertTownyMetaData(nation.getMetadata(), country);

        var leaderResident = UnitedLandsDataManager.instance().getCitizen(nation.getKing().getUUID());
        if (leaderResident != null) {
            leaderResident.addCountryRank("leader");
            leaderResident.save();
        }

        // Workaround for CMI UUID chaos
        // Check if there is an imported account for the country
        var accountHolder = BankAccountManager.instance().getBankAccountHolder(nation.getUUID());
        if (accountHolder == null) {
            United.logger().warning("No imported bank account found for " + country.getName() + ", attempting fix...");

            accountHolder = BankAccountManager.instance().getBankAccountHolder(country.getName());
            if (accountHolder == null) {
                United.logger().warning("Could not find named account for " + country.getName() + ", fix impossible.");
            } else {
                var balance = accountHolder.getAccount().getBalance();
                BankAccountManager.instance().remove(accountHolder.getUuid());
                United.logger()
                        .warning("Removed faulty bank account of " + country.getName() + ", adding new account...");
                BankAccountManager.instance().deposit(country.getUuid(), country.getName(), balance, null, null);
                United.logger().warning("New account created for " + country.getName() + ".");
            }

        }

        var finalCountry = country;
        return UnitedLandsDataManager.instance().createCountryDbDataAsync(country).thenAccept(result -> {
            UnitedLandsDataManager.instance().registerCountry(finalCountry);
            United.messenger().send(sender, "admin.towny.import.success-country", nation.getName());
        });

    }

    private Collection<TownBlock> discardOutposts(Town town, Collection<TownBlock> plots, Coordinates homeChunkCoord, List<String> outpostRemovalLog) {

        Map<Coordinates, TownBlock> plotsByCoordinates = new HashMap<>();
        for (var plot : plots)
            plotsByCoordinates.put(new Coordinates(plot.getX(), plot.getZ(), plot.getWorld().getName()), plot);

        var clusters = MapGeometry.findClusters(plotsByCoordinates.keySet().stream()
                .map(MapGeometry.MapChunk::new)
                .collect(Collectors.toSet()));

        if (clusters.size() <= 1)
            return plots;

        ChunkCluster homeCluster = clusters.stream()
                .filter(c -> c.getChunks().stream().anyMatch(ch -> ch.getCoordinates().equals(homeChunkCoord)))
                .findFirst()
                .orElse(null);

        if (homeCluster == null) {
            United.logger().warning("Town " + town.getName() + " has " + clusters.size()
                    + " plot clusters, but none contains the home chunk " + homeChunkCoord.toCleanString()
                    + ". No outposts were removed.");
            return plots;
        }

        List<TownBlock> keptPlots = new ArrayList<>();
        for (var chunk : homeCluster.getChunks())
            keptPlots.add(plotsByCoordinates.get(chunk.getCoordinates()));

        int discardedPlots = 0;
        int discardedClusters = 0;
        for (var cluster : clusters) {
            if (cluster == homeCluster)
                continue;

            var anchor = cluster.getChunks().stream()
                    .map(ch -> ch.getCoordinates())
                    .min(Comparator.comparingInt(Coordinates::getX).thenComparingInt(Coordinates::getZ))
                    .orElseThrow();

            discardedPlots += cluster.getChunks().size();
            discardedClusters++;

            United.logger().warning("Outpost removal: discarded cluster of " + cluster.getChunks().size()
                    + " plot(s) of town " + town.getName() + " (" + town.getUUID() + ") at "
                    + anchor.toCleanString() + ".");
        }

        outpostRemovalLog.add("Outpost removal: town " + town.getName() + " (" + town.getUUID() + ") lost "
                + discardedPlots + " plot(s) in " + discardedClusters + " cluster(s), keeping " + keptPlots.size()
                + " plot(s) in the home cluster.");

        return keptPlots;
    }

    private SettlementChunk convertTownBlockToSettlementChunk(Town town, TownBlock block) {

        SettlementChunk chunk = new SettlementChunk();
        chunk.setUuid(UUID.randomUUID());

        chunk.setCoordinates(new Coordinates(block.getX(), block.getZ(), block.getWorld().getName()));

        var townPerms = town.getPermissions();
        var blockPerms = block.getPermissions();

        if (townPerms.mobs != blockPerms.mobs) {
            chunk.setAllowAnimals(blockPerms.mobs);
            chunk.setAllowMonsters(blockPerms.mobs);
        }
        if (townPerms.fire != blockPerms.fire)
            chunk.setAllowFire(blockPerms.fire);
        if (townPerms.explosion != blockPerms.explosion)
            chunk.setAllowExplosions(blockPerms.explosion);
        if (townPerms.pvp != blockPerms.pvp)
            chunk.setAllowPvp(blockPerms.pvp);

        if (!block.hasResident() && block.isForSale())
            chunk.setSalePrice((int) Math.round(block.getPlotPrice()));

        var placePerms = getPlotMembershipFlags(townPerms, blockPerms, ActionType.BUILD);
        var breakPerms = getPlotMembershipFlags(townPerms, blockPerms, ActionType.DESTROY);
        var switchPerms = getPlotMembershipFlags(townPerms, blockPerms, ActionType.SWITCH);
        var blockUsePerms = getPlotMembershipFlags(townPerms, blockPerms, ActionType.ITEM_USE);

        chunk.setPlacePermissions(placePerms);
        chunk.setBreakPermissions(breakPerms);
        chunk.setSwitchPermissions(switchPerms);
        chunk.setInteractPermissions(switchPerms);
        chunk.setContainerPermissions(switchPerms);
        chunk.setBlockUsePermissions(blockUsePerms);

        return chunk;
    }

    private static final String DEFAULT_PLOT_TYPE = "none";

    private static final Map<String, String> TOWNY_PLOT_TYPE_MAPPING = Map.of(
            "default", DEFAULT_PLOT_TYPE,
            "residential", DEFAULT_PLOT_TYPE,
            "shop", DEFAULT_PLOT_TYPE,
            "commercial", DEFAULT_PLOT_TYPE,
            "jail", DEFAULT_PLOT_TYPE,
            "embassy", "freehold");

    private String convertTownBlockType(Settlement settlement, TownBlock block) {
        var townyType = block.getTypeName() != null ? block.getTypeName().toLowerCase() : "default";
        var type = TOWNY_PLOT_TYPE_MAPPING.getOrDefault(townyType, townyType);
        if (type.equals(DEFAULT_PLOT_TYPE))
            return DEFAULT_PLOT_TYPE;

        var plotType = PermissionManager.instance().getPlotType(type);
        if (plotType == null) {
            United.logger().warning("Towny plot type '" + townyType + "' at " + block.getX() + "/" + block.getZ()
                    + " in " + settlement.getName() + " has no matching plot type, using '" + DEFAULT_PLOT_TYPE
                    + "'.");
            return DEFAULT_PLOT_TYPE;
        }

        if (plotType.maxPerSettlement() != -1
                && settlement.getChunksOfType(type).size() >= plotType.maxPerSettlement()) {
            United.logger().warning("Towny plot type '" + townyType + "' at " + block.getX() + "/" + block.getZ()
                    + " in " + settlement.getName() + " exceeds the limit of " + plotType.maxPerSettlement()
                    + ", using '" + DEFAULT_PLOT_TYPE + "'.");
            return DEFAULT_PLOT_TYPE;
        }

        return type;
    }

    private int getPlotMembershipFlags(TownyPermission townPerms, TownyPermission plotPerms, ActionType action) {
        int membership = LocationMembership.UNSET;

        var anyOverrides = townPerms.getResidentPerm(action) != plotPerms.getResidentPerm(action) ||
                townPerms.getNationPerm(action) != plotPerms.getNationPerm(action) ||
                townPerms.getAllyPerm(action) != plotPerms.getAllyPerm(action) ||
                townPerms.getOutsiderPerm(action) != plotPerms.getOutsiderPerm(action);

        if (!anyOverrides)
            return membership;

        membership |= LocationMembership.OWNER | LocationMembership.TRUSTED;

        if (plotPerms.getResidentPerm(action)) {
            membership |= LocationMembership.SETTLEMENT_RESIDENT;
        }

        if (plotPerms.getNationPerm(action)) {
            membership |= LocationMembership.COUNTRY_RESIDENT;
        }

        if (plotPerms.getAllyPerm(action)) {
            membership |= LocationMembership.ALLY;
        }

        if (plotPerms.getOutsiderPerm(action)) {
            membership |= LocationMembership.FOREIGNER;
        }

        return membership;
    }

    private int getMembershipFlags(TownyPermission perms, ActionType action) {
        int membership = LocationMembership.OWNER | LocationMembership.TRUSTED;
        if (perms.getResidentPerm(action)) {
            membership |= LocationMembership.SETTLEMENT_RESIDENT;
        }
        if (perms.getNationPerm(action)) {
            membership |= LocationMembership.COUNTRY_RESIDENT;
        }
        if (perms.getAllyPerm(action)) {
            membership |= LocationMembership.ALLY;
        }
        if (perms.getOutsiderPerm(action)) {
            membership |= LocationMembership.FOREIGNER;
        }
        return membership;
    }

    private void convertTownyMetaData(Collection<CustomDataField<?>> townyMeta, MetadataHolder holder) {
        for (var tmf : townyMeta) {
            var type = tmf.getTypeID();
            switch (type) {
                case "towny_booldf":
                    var boolMeta = new BooleanMetaDataField(tmf.getKey());
                    boolMeta.setLabel(tmf.getLabel());
                    boolMeta.setShowInScreens(tmf.shouldDisplayInStatus());
                    boolMeta.setValue(((BooleanDataField) tmf).getValue());
                    holder.addMetadata(boolMeta);
                    break;
                case "towny_decdf":
                    var doubleMeta = new DoubleMetaDataField(tmf.getKey());
                    doubleMeta.setLabel(tmf.getLabel());
                    doubleMeta.setShowInScreens(tmf.shouldDisplayInStatus());
                    doubleMeta.setValue(((DecimalDataField) tmf).getValue());
                    holder.addMetadata(doubleMeta);
                    break;
                case "towny_intdf":
                    var intMeta = new IntegerMetaDataField(tmf.getKey());
                    intMeta.setLabel(tmf.getLabel());
                    intMeta.setShowInScreens(tmf.shouldDisplayInStatus());
                    intMeta.setValue(((IntegerDataField) tmf).getValue());
                    holder.addMetadata(intMeta);
                    break;
                case "towny_locationdf":
                    var locMeta = new LocationMetaDataField(tmf.getKey());
                    locMeta.setLabel(tmf.getLabel());
                    locMeta.setShowInScreens(tmf.shouldDisplayInStatus());
                    locMeta.setValue(((LocationDataField) tmf).getValue());
                    holder.addMetadata(locMeta);
                    break;
                case "towny_longdf":
                    var longMeta = new LongMetaDataField(tmf.getKey());
                    longMeta.setLabel(tmf.getLabel());
                    longMeta.setShowInScreens(tmf.shouldDisplayInStatus());
                    longMeta.setValue(((LongDataField) tmf).getValue());
                    holder.addMetadata(longMeta);
                    break;
                default:
                    var stringMeta = new StringMetaDataField(tmf.getKey());
                    stringMeta.setLabel(tmf.getLabel());
                    stringMeta.setShowInScreens(tmf.shouldDisplayInStatus());
                    stringMeta.setValue(String.valueOf(tmf.getValue()));
                    holder.addMetadata(stringMeta);
                    break;
            }
        }
    }

}
