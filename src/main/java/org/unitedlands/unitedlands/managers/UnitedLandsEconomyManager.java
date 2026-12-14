package org.unitedlands.unitedlands.managers;

import java.math.BigDecimal;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.unitedlands.classes.events.UnitedLandsPreActionEvent;
import org.unitedlands.unitedlands.UnitedLands;
import org.unitedlands.unitedlands.classes.BankRecord;
import org.unitedlands.unitedlands.classes.BankRecordTransactionType;
import org.unitedlands.unitedlands.classes.Citizen;
import org.unitedlands.unitedlands.classes.Country;
import org.unitedlands.unitedlands.classes.GeopolObject;
import org.unitedlands.unitedlands.classes.Settlement;
import org.unitedlands.unitedlands.classes.configs.UnitedLandsConfig;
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

    public void loadEconomy() {
        economyProvider = null;
        if (UnitedLands.instance().getServer().getPluginManager().getPlugin("Vault") == null)
            throw new IllegalStateException("Vault is not installed, so no economy is available.");

        economyProvider = new VaultEconomyProvider(UnitedLands.instance());
        United.logger().info("Found Vault, enabling economy...", "UnitedLands");
    }

    private IEconomyProvider provider() {
        if (economyProvider == null)
            throw new IllegalStateException("No economy is loaded.");
        return economyProvider;
    }

    public boolean hasAccount(UUID uuid) {
        return provider().hasEconomyAccount(uuid);
    }

    public String format(int amount) {
        return provider().format(BigDecimal.valueOf(amount));
    }

    public String format(double amount) {
        return provider().format(BigDecimal.valueOf(amount));
    }

    public String format(BigDecimal amount) {
        return provider().format(amount);
    }

    public void createAccount(UUID uuid, String name) {
        provider().createEconomyAccount(uuid, name);
    }

    public void deleteAccount(UUID uuid) {
        provider().deleteEconomyAccount(uuid);
    }

    public BigDecimal getBalance(UUID uuid) {
        return provider().getBalance(uuid);
    }

    public boolean hasNegativeBalance(UUID uuid) {
        return getBalance(uuid).signum() < 0;
    }

    public boolean has(UUID uuid, double amount) {
        return has(uuid, BigDecimal.valueOf(amount));
    }

    public boolean has(UUID uuid, BigDecimal amount) {
        return provider().has(uuid, amount);
    }

    public boolean deposit(UUID uuid, int amount, BankRecordTransactionType type, String reason) {
        return deposit(uuid, BigDecimal.valueOf(amount), type, reason);
    }

    public boolean deposit(UUID uuid, double amount, BankRecordTransactionType type, String reason) {
        return deposit(uuid, BigDecimal.valueOf(amount), type, reason);
    }

    public boolean deposit(UUID uuid, BigDecimal amount, BankRecordTransactionType type, String reason) {
        if (provider().deposit(uuid, amount)) {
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
        return recordWithdrawal(provider().withdraw(uuid, amount), uuid, amount, type, reason);
    }

    public boolean withdrawAllowingDebt(UUID uuid, double amount, BankRecordTransactionType type, String reason) {
        return withdrawAllowingDebt(uuid, BigDecimal.valueOf(amount), type, reason);
    }

    public boolean withdrawAllowingDebt(UUID uuid, BigDecimal amount, BankRecordTransactionType type, String reason) {
        return recordWithdrawal(provider().withdrawAllowingDebt(uuid, amount), uuid, amount, type, reason);
    }

    private boolean recordWithdrawal(boolean success, UUID uuid, BigDecimal amount, BankRecordTransactionType type, String reason) {
        if (!success)
            return false;
        saveBankRecord(uuid, amount.negate(), type, reason);
        fireBalanceUpdate(uuid);
        return true;
    }

    public boolean transfer(UUID from, UUID to, BigDecimal amount, BankRecordTransactionType type, String withdrawReason, String depositReason) {
        if (!withdraw(from, amount, type, withdrawReason))
            return false;
        if (deposit(to, amount, type, depositReason))
            return true;
        if (!deposit(from, amount, type, "Refund: " + withdrawReason))
            United.logger().error("Transfer of " + format(amount) + " from " + from + " to " + to
                    + " failed and could not be refunded.", "UnitedLands");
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
            liftBankruptcyIfRecovered(settlement);
            new SettlementBalanceChangedEvent(settlement).callEvent();
            return;
        }

        var country = dataManager.getCountry(uuid);
        if (country != null) {
            liftBankruptcyIfRecovered(country);
            new CountryBalanceChangedEvent(country).callEvent();
        }
    }

    public boolean liftBankruptcyIfRecovered(GeopolObject holder) {
        if (!holder.isBankrupt())
            return true;

        int threshold;
        Set<Player> members;
        String notice;
        if (holder instanceof Settlement settlement) {
            threshold = UnitedLandsConfig.get().economy().costs().settlement().bankruptcyStopThreshold();
            members = settlement.getOnlinePlayers();
            notice = "new-day.settlement-bankruptcy-lifted-notice";
        } else if (holder instanceof Country country) {
            threshold = UnitedLandsConfig.get().economy().costs().country().bankruptcyStopThreshold();
            members = country.getOnlinePlayers();
            notice = "new-day.country-bankruptcy-lifted-notice";
        } else {
            return false;
        }

        if (getBalance(holder.getUuid()).compareTo(BigDecimal.valueOf(threshold)) < 0)
            return false;

        holder.setBankrupt(false);
        holder.setBankruptcyTimestamp(null);
        holder.save();

        United.logger().info(holder.getName() + " is no longer bankrupt.", "UnitedLands");
        United.messenger().send(members, notice, format(threshold));
        return true;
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
            if (!deposit(citizen.getUuid(), amount, type, reason))
                return false;
            if (!withdrawAllowingDebt(citizen.getUuid(), settlementShare, BankRecordTransactionType.TAX, "Tax"))
                return true;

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

            if (!deposit(settlement.getUuid(), amount, type, reason))
                return false;
            if (!withdrawAllowingDebt(settlement.getUuid(), countryShare, BankRecordTransactionType.TAX, "Tax"))
                return true;

            if (!deposit(settlement.getCountry().getUuid(), countryShare, BankRecordTransactionType.TAX, "Tax"))
                deposit(settlement.getUuid(), countryShare, BankRecordTransactionType.TAX, "Refund: Tax");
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
