package org.unitedlands.unitedlands.integrations.economy;

import java.math.BigDecimal;
import java.util.UUID;

import org.bukkit.plugin.RegisteredServiceProvider;
import org.unitedlands.unitedlands.UnitedLands;
import org.unitedlands.utils.United;

import net.milkbowl.vault2.economy.Economy;
import net.milkbowl.vault2.economy.EconomyResponse.ResponseType;

public class VaultEconomyProvider implements IEconomyProvider {

    private static final String PLUGIN_NAME = "UnitedLands";
    private static final String DEBT_PLUGIN_NAME = "UnitedLands-Debt";

    private Economy economy;

    protected final UnitedLands plugin;

    public VaultEconomyProvider(UnitedLands plugin) {
        this.plugin = plugin;
        loadEconomy();
    }

    private void loadEconomy() {
        RegisteredServiceProvider<Economy> rsp = plugin.getServer().getServicesManager().getRegistration(Economy.class);
        if (rsp == null) {
            throw new IllegalStateException("Vault is installed, but no economy plugin is registered with it.");
        }
        economy = rsp.getProvider();
    }

    

    @Override
    public boolean hasEconomyAccount(UUID uuid) {
        return economy.hasAccount(uuid);
    }

    @Override
    public String format(BigDecimal amount) {
        return economy.format(PLUGIN_NAME, amount);
    }

    @Override
    public void createEconomyAccount(UUID uuid, String name) {
        economy.createAccount(uuid, name, null, false);
    }

    @Override
    public void deleteEconomyAccount(UUID uuid) {
        economy.deleteAccount(PLUGIN_NAME, uuid);
    }

    @Override
    public BigDecimal getBalance(UUID uuid) {
        return economy.balance(PLUGIN_NAME, uuid);
    }

    @Override
    public boolean has(UUID uuid, BigDecimal amount) {
        return economy.has(PLUGIN_NAME, uuid, amount);
    }

    @Override
    public boolean deposit(UUID uuid, BigDecimal amount) {
        var response = economy.deposit(PLUGIN_NAME, uuid, amount);
        if (response.type != ResponseType.SUCCESS) {
            United.logger().warning("Error depositing to " + uuid.toString() + ": " + response.errorMessage, "UnitedLands");
        }
        return response.transactionSuccess();
    }

    @Override
    public boolean withdraw(UUID uuid, BigDecimal amount) {
        return withdraw(PLUGIN_NAME, uuid, amount);
    }

    @Override
    public boolean withdrawAllowingDebt(UUID uuid, BigDecimal amount) {
        return withdraw(DEBT_PLUGIN_NAME, uuid, amount);
    }

    private boolean withdraw(String pluginName, UUID uuid, BigDecimal amount) {
        var response = economy.withdraw(pluginName, uuid, amount);
        if (response.type != ResponseType.SUCCESS) {
            United.logger().warning("Error withdrawing from " + uuid.toString() + ": " + response.errorMessage,
                    "UnitedLands");
        }
        return response.transactionSuccess();
    }

}
