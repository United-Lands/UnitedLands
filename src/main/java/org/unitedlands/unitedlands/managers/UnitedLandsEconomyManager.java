package org.unitedlands.unitedlands.managers;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

import org.apache.logging.log4j.util.InternalException;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.unitedlands.classes.events.UnitedLandsPreActionEvent;
import org.unitedlands.unitedlands.UnitedLands;
import org.unitedlands.unitedlands.classes.BankRecord;
import org.unitedlands.unitedlands.classes.BankRecordTransactionType;
import org.unitedlands.unitedlands.classes.Citizen;
import org.unitedlands.unitedlands.classes.Country;
import org.unitedlands.unitedlands.classes.GeopolObject;
import org.unitedlands.unitedlands.classes.Settlement;
import org.unitedlands.unitedlands.classes.events.country.CountryBalanceChangedEvent;
import org.unitedlands.unitedlands.classes.events.country.CountryPreWithdrawEvent;
import org.unitedlands.unitedlands.classes.events.settlement.SettlementBalanceChangedEvent;
import org.unitedlands.unitedlands.classes.events.settlement.SettlementPreWithdrawEvent;
import org.unitedlands.unitedlands.utils.PreActionUtils;
import org.unitedlands.unitedlands.integrations.economy.IEconomyProvider;
import org.unitedlands.unitedlands.integrations.economy.VaultEconomyProvider;
import org.unitedlands.utils.United;

public class UnitedLandsEconomyManager {

    private static UnitedLandsEconomyManager instance;

    public static UnitedLandsEconomyManager instance() {
        return instance;
    }

    private IEconomyProvider economyProvider;

    public UnitedLandsEconomyManager() {
        instance = this;
    }

    public boolean hasEconomy() {
        return economyProvider != null;
    }

    public void loadEconomy() {
        if (UnitedLands.instance().getServer().getPluginManager().getPlugin("Vault") != null) {
            try {
                economyProvider = new VaultEconomyProvider(UnitedLands.instance());
                United.logger().info("Found Vault, enabling economy...", "UnitedLands");
            } catch (InternalException ex) {
                economyProvider = null;
                United.logger().error("Error creating Vault economy provider.", "UnitedLands");
            }
        }
    }

    public boolean hasAccount(UUID uuid) {
        if (economyProvider == null)
            return false;
        return economyProvider.hasEconomyAccount(uuid);
    }

    public String format(int amount) {
        if (economyProvider == null)
            return String.valueOf(amount);
        return economyProvider.format(BigDecimal.valueOf(amount));
    }

    public String format(double amount) {
        if (economyProvider == null)
            return String.valueOf(amount);
        return economyProvider.format(BigDecimal.valueOf(amount));
    }

    public String format(BigDecimal amount) {
        if (economyProvider == null)
            return String.valueOf(amount);
        return economyProvider.format(amount);
    }

    public void createAccount(UUID uuid, String name) {
        if (economyProvider == null)
            return;
        economyProvider.createEconomyAccount(uuid, name);
    }

    public void deleteAccount(UUID uuid) {
        if (economyProvider == null)
            return;
        economyProvider.deleteEconomyAccount(uuid);
    }

    public BigDecimal getBalance(UUID uuid) {
        if (economyProvider == null)
            return new BigDecimal(Double.MAX_VALUE);
        return economyProvider.getBalance(uuid);
    }

    public boolean has(UUID uuid, double amount) {
        return has(uuid, BigDecimal.valueOf(amount));
    }

    public boolean has(UUID uuid, BigDecimal amount) {
        if (economyProvider == null)
            return true;
        return economyProvider.has(uuid, amount);
    }

    public boolean deposit(UUID uuid, int amount, BankRecordTransactionType type, String reason) {
        return deposit(uuid, BigDecimal.valueOf(amount), type, reason);
    }

    public boolean deposit(UUID uuid, double amount, BankRecordTransactionType type, String reason) {
        return deposit(uuid, BigDecimal.valueOf(amount), type, reason);
    }

    public boolean deposit(UUID uuid, BigDecimal amount, BankRecordTransactionType type, String reason) {
        if (economyProvider == null)
            return true;
        if (economyProvider.deposit(uuid, amount)) {
            saveBankRecord(uuid, amount, type, reason);
            fireBalanceUpdate(uuid);
            return true;
        }
        return false;
    }

    public boolean withdraw(UUID uuid, int amount, BankRecordTransactionType type, String reason) {
        return withdraw(uuid, BigDecimal.valueOf(amount), type, reason);
    }

    public boolean withdraw(UUID uuid, double amount, BankRecordTransactionType type, String reason) {
        return withdraw(uuid, BigDecimal.valueOf(amount), type, reason);
    }

    public boolean withdraw(UUID uuid, BigDecimal amount, BankRecordTransactionType type, String reason) {
        if (economyProvider == null)
            return true;
        if (economyProvider.withdraw(uuid, amount)) {
            saveBankRecord(uuid, amount.multiply(BigDecimal.valueOf(-1)), type, reason);
            fireBalanceUpdate(uuid);
            return true;
        }
        return false;
    }

    public boolean withdrawFromTreasury(GeopolObject holder, BigDecimal amount, BankRecordTransactionType type, String reason, CommandSender initiator) {
        if (!checkTreasuryWithdrawal(holder, amount, type, initiator))
            return false;
        return withdraw(holder.getUuid(), amount, type, reason);
    }

    public boolean checkTreasuryWithdrawal(GeopolObject holder, BigDecimal amount, BankRecordTransactionType type, CommandSender initiator) {
        UnitedLandsPreActionEvent preEvent = null;
        if (holder instanceof Settlement settlement)
            preEvent = new SettlementPreWithdrawEvent(settlement, amount, type, initiator);
        else if (holder instanceof Country country)
            preEvent = new CountryPreWithdrawEvent(country, amount, type, initiator);

        return preEvent == null || PreActionUtils.call(preEvent);
    }

    private void fireBalanceUpdate(UUID uuid) {
        if (!Bukkit.isPrimaryThread()) {
            Bukkit.getScheduler().runTask(UnitedLands.instance(), () -> fireBalanceUpdate(uuid));
            return;
        }

        var dataManager = UnitedLandsDataManager.instance();

        var settlement = dataManager.getSettlement(uuid);
        if (settlement != null) {
            new SettlementBalanceChangedEvent(settlement).callEvent();
            return;
        }

        var country = dataManager.getCountry(uuid);
        if (country != null)
            new CountryBalanceChangedEvent(country).callEvent();
    }

    // Helper methods for tax modes

    public boolean depositAndTax(Citizen citizen, double amount, BankRecordTransactionType type, String reason) {
        if (!citizen.hasSettlement()) {
            return deposit(citizen.getUuid(), amount, type, reason);
        } else {
            var percent = citizen.getSettlement().getTax();

            if (percent == 0)
                return deposit(citizen.getUuid(), amount, type, reason);

            var settlementShare = amount * percent;

            // Do two separate transactions so that the bankhistory properly shows taxes
            deposit(citizen.getUuid(), amount, type, reason);
            withdraw(citizen.getUuid(), settlementShare, BankRecordTransactionType.TAX, "Tax");

            // Run a tick later to show message after other payment messages in this tick
            Bukkit.getScheduler().runTaskLater(UnitedLands.instance(), () -> {
                United.messenger().send(citizen.getPlayer(), "player.money.paid-taxes", UnitedLandsEconomyManager.instance().format(settlementShare));
            }, 1);

            depositAndTax(citizen.getSettlement(), settlementShare, BankRecordTransactionType.TAX, "Tax");
            return true;
        }
    }

    public boolean depositAndTax(Settlement settlement, double amount, BankRecordTransactionType type, String reason) {
        if (!settlement.hasCountry()) {
            return deposit(settlement.getUuid(), amount, type, reason);
        } else {
            var percent = settlement.getCountry().getTax();

            if (percent == 0)
                return deposit(settlement.getUuid(), amount, type, reason);

            var countryShare = amount * percent;

            deposit(settlement.getUuid(), amount, type, reason);
            withdraw(settlement.getUuid(), countryShare, BankRecordTransactionType.TAX, "Tax");

            deposit(settlement.getCountry().getUuid(), countryShare, BankRecordTransactionType.TAX, "Tax");
            return true;
        }
    }

    // Logging

    // Method for writing records from external plugins that would otherwise not
    // show up in UnitedLands bank history
    public void addVirtualBankRecord(UUID objectId, BigDecimal amount, BankRecordTransactionType type, String message) {
        saveBankRecord(objectId, amount, type, message);
    }

    private void saveBankRecord(UUID objectId, BigDecimal amount, BankRecordTransactionType type, String message) {
        var record = new BankRecord(objectId, amount.doubleValue(), type, message);
        try {
            UnitedLandsDataManager.instance().createBankRecordDbData(record);
        } catch (Exception ex) {
            United.logger().error("Failed to create bank record: " + ex.getMessage(), "UnitedLands");
        }
    }

    public CompletableFuture<List<BankRecord>> getBankRecordsAsync(UUID objectId, int page, int pageSize) {
        return UnitedLandsDataManager.instance().getBankRecordsAsync(objectId, page, pageSize);
    }

}
