package org.unitedlands.unitedlands.tasks;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.logging.Level;
import java.util.stream.Collectors;

import org.bukkit.Bukkit;
import org.unitedlands.unitedlands.UnitedLands;
import org.unitedlands.unitedlands.classes.BankRecord;
import org.unitedlands.unitedlands.classes.BankRecordTransactionType;
import org.unitedlands.unitedlands.classes.Citizen;
import org.unitedlands.unitedlands.classes.Country;
import org.unitedlands.unitedlands.classes.GeopolObject;
import org.unitedlands.unitedlands.classes.PlaytimeRecord;
import org.unitedlands.unitedlands.classes.Settlement;
import org.unitedlands.unitedlands.classes.ULCINCRecord;
import org.unitedlands.unitedlands.classes.configs.UnitedLandsConfig;
import org.unitedlands.unitedlands.classes.events.NewDayEvent;
import org.unitedlands.unitedlands.classes.events.country.CountryBankruptEvent;
import org.unitedlands.unitedlands.classes.events.country.CountryPreBankruptcyRemovalEvent;
import org.unitedlands.unitedlands.classes.events.country.CountryRemovalCause;
import org.unitedlands.unitedlands.classes.events.country.CountryULCINCCalculationEvent;
import org.unitedlands.unitedlands.classes.events.settlement.SettlementBankruptEvent;
import org.unitedlands.unitedlands.classes.events.settlement.SettlementPreBankruptcyRemovalEvent;
import org.unitedlands.unitedlands.managers.TitleManager;
import org.unitedlands.unitedlands.managers.UnitedLandsDataManager;
import org.unitedlands.unitedlands.managers.UnitedLandsEconomyManager;
import org.unitedlands.unitedlands.schedulers.NewDayScheduler;
import org.unitedlands.unitedlands.utils.ActivityScoreCalculator;
import org.unitedlands.unitedlands.utils.CostUtils;
import org.unitedlands.utils.United;
import org.unitedlands.unitedlands.utils.PreActionUtils;
import org.unitedlands.unitedlands.classes.events.settlement.SettlementRemovalCause;

public class NewDayTask implements Runnable {

    private long dayStart;
    private volatile List<ULCINCRecord> previousUlcincRecords;
    private final List<String> ulcincSkipReasons = new CopyOnWriteArrayList<>();

    @Override
    public void run() {

        if (!NewDayScheduler.instance().tryStartNewDay()) {
            United.logger().warning("A new day is already in progress, skipping this run.", "UnitedLands");
            return;
        }

        dayStart = System.currentTimeMillis();

        try {
            United.messenger().broadcast("new-day.start");

            // Start the new day by handling citizen data asynchronously
            handleCitizens();
        } catch (Exception ex) {
            logError("starting the new day", ex);
            skipUlcinc("citizen data could not be processed");
            handleSettlementsAndCountries();
        }
    }

    private void handleCitizens() {

        var citizenIds = UnitedLandsDataManager.instance().getCitizens().stream().map(Citizen::getUuid).toList();

        // Update on a different thread due to potentially large number of playtime and
        // bank records
        Bukkit.getScheduler().runTaskAsynchronously(UnitedLands.instance(), () -> {

            try {
                previousUlcincRecords = UnitedLandsDataManager.instance()
                        .getRecentUlcincRecords(UnitedLandsConfig.get().general().newDay().ulcinc().smoothingDays());
            } catch (Exception ex) {
                logError("loading previous ULCINC records", ex);
                skipUlcinc("previous ULCINC records could not be loaded");
            }

            Map<UUID, Double> calculatedScores = null;
            try {
                calculatedScores = calculateActivityScores(citizenIds);
            } catch (Exception ex) {
                logError("calculating citizen activity scores", ex);
                skipUlcinc("citizen activity scores could not be calculated");
            }

            Map<UUID, Double> calculatedIncome = null;
            try {
                calculatedIncome = calculateIncome(citizenIds);
            } catch (Exception ex) {
                logError("calculating citizen income", ex);
                skipUlcinc("citizen trade income could not be calculated");
            }

            var scores = calculatedScores;
            var income = calculatedIncome;

            // Continue on main thread
            Bukkit.getScheduler().runTask(UnitedLands.instance(), () -> {

                try {
                    applyCitizenResults(scores, income);
                } catch (Exception ex) {
                    logError("updating citizen records", ex);
                    skipUlcinc("citizen records could not be updated");
                }

                // Proceed to settlements and countries
                handleSettlementsAndCountries();
            });
        });
    }

    private Map<UUID, Double> calculateActivityScores(List<UUID> citizenIds) {
        var playtimeRecords = UnitedLandsDataManager.instance().getRecentPlaytimeRecords(60);
        Map<UUID, List<PlaytimeRecord>> playtimeByPlayer = playtimeRecords.stream()
                .filter(r -> r.getPlayerUuid() != null)
                .collect(Collectors.groupingBy(PlaytimeRecord::getPlayerUuid));

        Map<UUID, Double> scores = new HashMap<>(citizenIds.size());
        for (UUID citizenId : citizenIds) {
            List<PlaytimeRecord> playerRecords = playtimeByPlayer.getOrDefault(citizenId, List.of());
            scores.put(citizenId, ActivityScoreCalculator.calculateActivityScore(playerRecords));
        }
        return scores;
    }

    private Map<UUID, Double> calculateIncome(List<UUID> citizenIds) {
        // We need both NPC and player trade income
        var incomeWindowStart = getIncomeWindowStart();
        var incomeRecords = new ArrayList<>(UnitedLandsDataManager.instance()
                .getBankRecords(BankRecordTransactionType.TRADE_NPC, incomeWindowStart, dayStart));
        incomeRecords.addAll(UnitedLandsDataManager.instance()
                .getBankRecords(BankRecordTransactionType.TRADE_PLAYER, incomeWindowStart, dayStart));

        Map<UUID, Double> incomeBySubject = incomeRecords.stream()
                .filter(r -> r.getSubject() != null)
                .collect(Collectors.groupingBy(BankRecord::getSubject,
                        Collectors.summingDouble(BankRecord::getAmount)));

        Map<UUID, Double> income = new HashMap<>(citizenIds.size());
        for (UUID citizenId : citizenIds)
            income.put(citizenId, incomeBySubject.getOrDefault(citizenId, 0d));
        return income;
    }

    private void applyCitizenResults(Map<UUID, Double> scores, Map<UUID, Double> income) {

        if (income != null) {
            for (var entry : income.entrySet()) {
                Citizen citizen = UnitedLandsDataManager.instance().getCitizen(entry.getKey());
                if (citizen != null)
                    citizen.setLastDayIncome(entry.getValue());
            }
        }

        if (scores == null)
            return;

        List<Citizen> changedCitizens = new ArrayList<>();
        for (var entry : scores.entrySet()) {
            Citizen citizen = UnitedLandsDataManager.instance().getCitizen(entry.getKey());
            if (citizen != null && citizen.getActivityScore() != entry.getValue()) {
                citizen.setActivityScore(entry.getValue());
                changedCitizens.add(citizen);
            }
        }

        United.logger().info("Updated activity scores, saving " + changedCitizens.size()
                + " of " + scores.size() + " citizen records");
        if (!changedCitizens.isEmpty())
            UnitedLandsDataManager.instance().updateCitizenDbData(changedCitizens);
    }

    private void skipUlcinc(String reason) {
        ulcincSkipReasons.add(reason);
    }

    private void handleSettlementsAndCountries() {
        try {
            handleSettlements();
        } catch (Exception ex) {
            logError("processing settlements", ex);
        }

        try {
            // Proceed to countries
            handleCountries();
        } catch (Exception ex) {
            logError("processing countries", ex);
        } finally {
            NewDayScheduler.instance().finishNewDay();
            new NewDayEvent(dayStart).callEvent();
        }
    }

    private void handleSettlements() {

        var settlements = new ArrayList<>(UnitedLandsDataManager.instance().getSettlements());

        for (Settlement settlement : settlements) {
            try {
                applyDailyAttributeChanges(settlement);
            } catch (Exception ex) {
                logError("applying daily attribute changes to settlement " + settlement.getName(), ex);
            }
            try {
                handleSettlement(settlement);
            } catch (Exception ex) {
                logError("processing settlement " + settlement.getName(), ex);
            }
        }

    }

    private void handleSettlement(Settlement settlement) {

        if (settlement.isBankrupt() && !UnitedLandsEconomyManager.instance().liftBankruptcyIfRecovered(settlement)) {

            var gracePeriod = UnitedLandsConfig.get().economy().costs().settlement().bankruptcyGracePeriod() * 1000;
            var elapsedTime = System.currentTimeMillis() - getBankruptcyTimestamp(settlement);

            if (elapsedTime > gracePeriod) {
                if (!PreActionUtils.call(new SettlementPreBankruptcyRemovalEvent(settlement))) {
                    United.logger().info("Removal of bankrupt settlement " + settlement.getName() + " was postponed.",
                            "UnitedLands");
                    return;
                }
                removeBankruptSettlement(settlement);
            }

        } else {
            var upkeep = CostUtils.getSettlementUpkeep(settlement);

            if (!UnitedLandsEconomyManager.instance().withdrawAllowingDebt(settlement.getUuid(), upkeep,
                    BankRecordTransactionType.UPKEEP, "Daily upkeep")) {
                United.logger().error("Settlement " + settlement.getName() + " could not pay "
                        + UnitedLandsEconomyManager.instance().format(upkeep) + " upkeep.", "UnitedLands");
                return;
            }
            United.logger().info("Settlement " + settlement.getName() + " paid "
                    + UnitedLandsEconomyManager.instance().format(upkeep) + " upkeep.");

            United.messenger().send(settlement.getOnlinePlayers(),
                    "new-day.settlement-upkeep-notice",
                    UnitedLandsEconomyManager.instance().format(upkeep));

            var balance = UnitedLandsEconomyManager.instance().getBalance(settlement.getUuid()).doubleValue();

            // If the new balance is below 0, mark the settlement as bankrupt.
            if (balance < 0) {
                settlement.setBankrupt(true);
                settlement.setBankruptcyTimestamp(System.currentTimeMillis());
                settlement.save();
                new SettlementBankruptEvent(settlement).callEvent();

                United.messenger().broadcast("new-day.settlement-bankrupt-broadcast",
                        settlement.getCleanName());

                United.messenger().send(settlement.getOnlinePlayers(),
                        "new-day.settlement-bankrupt-notice",
                        UnitedLandsEconomyManager.instance().format(
                                UnitedLandsConfig.get().economy().costs().settlement().bankruptcyStopThreshold()),
                        United.formatter().formatDuration(
                                UnitedLandsConfig.get().economy().costs().settlement().bankruptcyGracePeriod()
                                        * 1000));
            }
        }
    }

    private void handleCountries() {

        if (ulcincSkipReasons.isEmpty()) {
            try {
                calculateUlcinc();
            } catch (Exception ex) {
                logError("calculating ULCINC", ex);
            }
        } else {
            United.logger().warning("ULCINC was not calculated for this new day: "
                    + String.join("; ", ulcincSkipReasons) + ".", "UnitedLands");
        }

        for (Country country : new ArrayList<>(UnitedLandsDataManager.instance().getCountries())) {

            try {
                applyDailyAttributeChanges(country);
            } catch (Exception ex) {
                logError("applying daily attribute changes to country " + country.getName(), ex);
            }

            try {
                TitleManager.instance().checkTitleRequirements(country, true);
            } catch (Exception ex) {
                logError("checking title requirements of country " + country.getName(), ex);
            }

            try {
                handleCountryUpkeep(country);
            } catch (Exception ex) {
                logError("processing country " + country.getName(), ex);
            }
        }
    }

    private void calculateUlcinc() {

        // ULCINC totals

        // Get all citizens that are in a country
        List<Citizen> allCountryCitizens = UnitedLandsDataManager.instance().getCitizens().stream()
                .filter(c -> c.hasCountry()).toList();

        // Total trade income of all country citizens
        var totalIncome = allCountryCitizens.stream().collect(Collectors.summingDouble(Citizen::getLastDayIncome));
        // Total activity score of all country citizens
        var totalActivity = allCountryCitizens.stream().collect(Collectors.summingDouble(Citizen::getActivityScore));

        // Total number of country settlement on the map
        var totalSettlements = UnitedLandsDataManager.instance().getSettlements().stream().filter(s -> s.hasCountry())
                .collect(Collectors.counting());
        // Total number of regions on the map
        var totalRegions = UnitedLandsDataManager.instance().getRegions().size();

        // Get the total balances of countries and settlements. Store them for later
        // use.
        Map<UUID, Double> countryBalances = new HashMap<>();
        for (var country : UnitedLandsDataManager.instance().getCountries()) {
            var balance = 0d;
            balance += country.getBalance();
            for (var settlement : country.getSettlements()) {
                balance += settlement.getBalance();
            }
            countryBalances.put(country.getUuid(), Math.max(0d, balance));
        }

        // Total wealth of all countries and their settlements
        var totalWealth = countryBalances.values().stream().collect(Collectors.summingDouble(Double::valueOf));

        var smoothingDays = UnitedLandsConfig.get().general().newDay().ulcinc().smoothingDays();
        var wealthWeight = UnitedLandsConfig.get().general().newDay().ulcinc().economyWeights().wealth();
        var incomeWeight = UnitedLandsConfig.get().general().newDay().ulcinc().economyWeights().income();
        var regionWeight = UnitedLandsConfig.get().general().newDay().ulcinc().geographyWeights().region();
        var settlementWeight = UnitedLandsConfig.get().general().newDay().ulcinc().geographyWeights().settlement();

        Map<UUID, List<ULCINCRecord>> ulcincRecordsByCountry = previousUlcincRecords.stream()
                .filter(r -> r.getCountryId() != null)
                .collect(Collectors.groupingBy(ULCINCRecord::getCountryId));

        List<ULCINCRecord> newUlcincRecords = new ArrayList<>();

        for (Country country : new ArrayList<>(UnitedLandsDataManager.instance().getCountries())) {

            try {

                // ULCINC calculations

                var countryCitizens = country.getCitizens();

                var countryIncome = countryCitizens.stream()
                        .collect(Collectors.summingDouble(Citizen::getLastDayIncome));
                var countryActivity = countryCitizens.stream()
                        .collect(Collectors.summingDouble(Citizen::getActivityScore));
                var countryWealth = countryBalances.get(country.getUuid());
                var countrySettlements = country.getSettlements().size();
                var countryRegions = country.getRegions().size();

                // Gather today's indices
                // Check for null divisions and use Math.max() to clamp to score >= 0

                var activityIndex = 0d;
                if (totalActivity > 0d) {
                    activityIndex = Math.max(0d, countryActivity / totalActivity);
                }

                var economyIndex = 0d;
                var economyWeightedShares = 0d;
                var economyWeightSum = 0d;
                if (totalIncome > 0d) {
                    economyWeightedShares += incomeWeight * Math.max(0d, countryIncome / totalIncome);
                    economyWeightSum += incomeWeight;
                }
                if (totalWealth > 0d && Double.isFinite(totalWealth)) {
                    economyWeightedShares += wealthWeight * (countryWealth / totalWealth);
                    economyWeightSum += wealthWeight;
                }
                if (economyWeightSum > 0d) {
                    economyIndex = Math.max(0d, economyWeightedShares / economyWeightSum);
                }

                var miltaryIndex = 0d;

                var geographyIndex = 0d;
                if (totalRegions > 0d && totalSettlements > 0d) {
                    geographyIndex = Math.max(0,
                            ((regionWeight * (double) countryRegions)
                                    + (settlementWeight * (double) countrySettlements)) /
                                    ((settlementWeight * (double) totalSettlements)
                                            + (regionWeight * (double) totalRegions)));
                }

                // Fire country calculation event so other plugins might fill or alter the
                // scores
                var ulcincEvent = new CountryULCINCCalculationEvent(country, activityIndex, economyIndex, miltaryIndex, geographyIndex);
                ulcincEvent.callEvent();

                var newTotalIndex = ((ulcincEvent.getFinalActivityIndex() + ulcincEvent.getFinalEconomyIndex()
                        + ulcincEvent.getFinalMilitaryIndex() + ulcincEvent.getFinalGeographicIndex()) / 4d) * 100d;

                // Get previous records for this country
                var oldUlcincRecords = ulcincRecordsByCountry.getOrDefault(country.getUuid(), List.of()).stream()
                        .sorted(Comparator.comparingLong(ULCINCRecord::getTimestamp).reversed())
                        .limit(smoothingDays)
                        .toList();
                // Sum the totals for smoothing
                var oldTotalIndexSum = oldUlcincRecords.stream()
                        .collect(Collectors.summingDouble(ULCINCRecord::getTotalIndex));

                // The new score
                var smoothedTotalIndex = (oldTotalIndexSum + newTotalIndex) / ((double) oldUlcincRecords.size() + 1d);

                var countryRecord = new ULCINCRecord(country, ulcincEvent.getFinalActivityIndex(), ulcincEvent.getFinalEconomyIndex(), 
                    ulcincEvent.getFinalMilitaryIndex(), ulcincEvent.getFinalGeographicIndex(),
                        newTotalIndex, smoothedTotalIndex);
                countryRecord.setTimestamp(dayStart);
                newUlcincRecords.add(countryRecord);

                country.setUlcinc(smoothedTotalIndex);
                country.save();

            } catch (Exception ex) {
                logError("calculating ULCINC of country " + country.getName(), ex);
            }

        }

        // Save the new ULCINC records in one batch

        UnitedLandsDataManager.instance().createUlcincRecordDbData(newUlcincRecords);
        United.logger().info("Saving " + newUlcincRecords.size() + " ULCINC records...");

        United.logger().info("------------ New Day Statistics ---------------");
        United.logger().info("Total country players: " + allCountryCitizens.size());
        United.logger()
                .info("Total activity of country players: " + totalActivity + " (average: "
                        + String.format("%,.2f",
                                allCountryCitizens.isEmpty() ? 0d : totalActivity / allCountryCitizens.size())
                        + " per player)");
        United.logger().info("Total income of country players: " + String.format("%,.2f", totalIncome));
        United.logger().info("Total country and settlement wealth: " + String.format("%,.2f", totalWealth));
        United.logger().info("----------------------------------------------");
    }

    private void handleCountryUpkeep(Country country) {

        if (country.isBankrupt() && !UnitedLandsEconomyManager.instance().liftBankruptcyIfRecovered(country)) {
            var gracePeriod = UnitedLandsConfig.get().economy().costs().country().bankruptcyGracePeriod() * 1000;
            var elapsedTime = System.currentTimeMillis() - getBankruptcyTimestamp(country);

            if (elapsedTime > gracePeriod) {
                if (!PreActionUtils.call(new CountryPreBankruptcyRemovalEvent(country))) {
                    United.logger().info("Removal of bankrupt country " + country.getName() + " was postponed.",
                            "UnitedLands");
                    return;
                }
                removeBankruptCountry(country);
            }

        } else {

            var upkeep = CostUtils.getCountryUpkeep(country);

            if (!UnitedLandsEconomyManager.instance().withdrawAllowingDebt(country.getUuid(), upkeep,
                    BankRecordTransactionType.UPKEEP, "Daily upkeep")) {
                United.logger().error("Country " + country.getName() + " could not pay "
                        + UnitedLandsEconomyManager.instance().format(upkeep) + " upkeep.", "UnitedLands");
                return;
            }
            United.logger().info("Country " + country.getName() + " paid "
                    + UnitedLandsEconomyManager.instance().format(upkeep) + " upkeep.", "UnitedLands");

            United.messenger().send(country.getOnlinePlayers(),
                    "new-day.country-upkeep-notice",
                    UnitedLandsEconomyManager.instance().format(upkeep));

            var balance = UnitedLandsEconomyManager.instance().getBalance(country.getUuid()).doubleValue();

            // If the new balance is below 0, mark the country as bankrupt.
            if (balance < 0) {
                country.setBankrupt(true);
                country.setBankruptcyTimestamp(System.currentTimeMillis());
                country.save();
                new CountryBankruptEvent(country).callEvent();

                United.messenger().broadcast("new-day.country-bankrupt-broadcast",
                        country.getCleanName());

                United.messenger().send(country.getOnlinePlayers(),
                        "new-day.country-bankrupt-notice",
                        UnitedLandsEconomyManager.instance()
                                .format(UnitedLandsConfig.get().economy().costs().country()
                                        .bankruptcyStopThreshold()),
                        United.formatter().formatDuration(
                                UnitedLandsConfig.get().economy().costs().country().bankruptcyGracePeriod()
                                        * 1000));
            }
        }
    }

    private void removeBankruptSettlement(Settlement settlement) {
        Country country = null;
        Settlement newCapital = null;

        if (settlement.isCapital()) {
            country = settlement.getCountry();
            newCapital = findClosestSettlement(settlement, country);

            if (newCapital == null) {
                United.logger().info("Bankrupt settlement " + settlement.getName() + " is the only settlement of "
                        + country.getName() + ", removing the country first.", "UnitedLands");
                if (!UnitedLandsDataManager.instance().removeCountry(country, CountryRemovalCause.BANKRUPTCY, null)) {
                    United.logger().info("Removal of bankrupt settlement " + settlement.getName()
                            + " was postponed because the removal of " + country.getName() + " was cancelled.", "UnitedLands");
                    return;
                }
                country = null;
            }
        }

        if (!UnitedLandsDataManager.instance().removeSettlement(settlement, SettlementRemovalCause.BANKRUPTCY, null)) {
            United.logger().info("Removal of bankrupt settlement " + settlement.getName() + " was postponed.", "UnitedLands");
            return;
        }

        United.logger().info("Removed settlement " + settlement.getName()
                + " after exceeding the bankruptcy grace period.", "UnitedLands");

        if (country != null && newCapital != null) {
            country.setCapital(newCapital);
            country.saveAndRender();

            var mayor = newCapital.getMayor();
            if (mayor != null && !mayor.hasCountryRank("leader")) {
                mayor.addCountryRank("leader");
                mayor.save();
            }

            United.logger().info(newCapital.getName() + " is now the capital of " + country.getName() + ".",
                    "UnitedLands");
            United.messenger().broadcast("new-day.capital-removed-broadcast", settlement.getCleanName(),
                    newCapital.getCleanName(), country.getCleanName());
        } else {
            United.messenger().broadcast("new-day.settlement-removed-broadcast", settlement.getCleanName());
        }
    }

    private Settlement findClosestSettlement(Settlement origin, Country country) {
        var originCoordinates = origin.getHomeChunkCoordinates();
        return country.getSettlements().stream()
                .filter(s -> !s.equals(origin))
                .min(Comparator
                        .comparing((Settlement s) -> !originCoordinates.getWorldName()
                                .equals(s.getHomeChunkCoordinates().getWorldName()))
                        .thenComparingDouble(s -> originCoordinates.distance(s.getHomeChunkCoordinates())))
                .orElse(null);
    }

    private void removeBankruptCountry(Country country) {
        if (!UnitedLandsDataManager.instance().removeCountry(country, CountryRemovalCause.BANKRUPTCY, null)) {
            United.logger().info("Removal of bankrupt country " + country.getName() + " was postponed.", "UnitedLands");
            return;
        }

        United.logger().info("Removed country " + country.getName()
                + " after exceeding the bankruptcy grace period.", "UnitedLands");
    }

    private void applyDailyAttributeChanges(GeopolObject object) {
        if (object.applyDailyAttributeChanges())
            object.save();
    }

    private long getIncomeWindowStart() {
        var lastNewDay = UnitedLandsDataManager.instance().getLatestUlcincTimestamp();
        if (lastNewDay != null && lastNewDay < dayStart)
            return lastNewDay;

        var newDaySettings = UnitedLandsConfig.get().general().newDay();
        long fallbackWindow = newDaySettings.useInterval()
                ? newDaySettings.intervalSeconds() * 1000L
                : 24L * 60 * 60 * 1000;
        return dayStart - fallbackWindow;
    }

    private long getBankruptcyTimestamp(GeopolObject object) {
        if (object.getBankruptcyTimestamp() == null) {
            object.setBankruptcyTimestamp(System.currentTimeMillis());
            object.save();
        }
        return object.getBankruptcyTimestamp();
    }

    private void logError(String step, Exception ex) {
        UnitedLands.instance().getLogger().log(Level.SEVERE, "New day: error while " + step + ": " + ex.getMessage(),
                ex);
    }

}
