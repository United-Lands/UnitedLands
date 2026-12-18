package org.unitedlands.unitedlands;

import java.util.concurrent.Executor;
import java.util.logging.Level;

import org.bukkit.Bukkit;
import org.bukkit.plugin.ServicePriority;
import org.bukkit.plugin.java.JavaPlugin;
import org.unitedlands.classes.ConfigFile;
import org.unitedlands.services.UnitedLanguageService;
import org.unitedlands.unitedlands.integrations.language.UnitedLandsLanguageService;
import org.unitedlands.unitedlands.managers.ChatChannelManager;
import org.unitedlands.unitedlands.managers.ConfirmationManager;
import org.unitedlands.unitedlands.managers.DisplayManager;
import org.unitedlands.unitedlands.managers.FlightManager;
import org.unitedlands.unitedlands.managers.GeopolAttributeManager;
import org.unitedlands.unitedlands.managers.IntegrationManager;
import org.unitedlands.unitedlands.managers.UnitedLandsEconomyManager;
import org.unitedlands.unitedlands.schedulers.NewDayScheduler;
import org.unitedlands.unitedlands.managers.UnitedLandsDataManager;
import org.unitedlands.unitedlands.managers.PermissionManager;
import org.unitedlands.unitedlands.managers.PlayerCacheManager;
import org.unitedlands.unitedlands.managers.PlaytimeManager;
import org.unitedlands.unitedlands.managers.TitleManager;
import org.unitedlands.libs.ormlite.logger.LoggerFactory;
import org.unitedlands.libs.ormlite.logger.NullLogBackend;

public class UnitedLands extends JavaPlugin {

    private static UnitedLands instance;

    private ConfigFile permissionConfig;

    private NewDayScheduler newDayScheduler;

    @Override
    public void onEnable() {

        LoggerFactory.setLogBackendFactory(new NullLogBackend.NullLogBackendFactory());

        instance = this;

        saveDefaultConfig();

        permissionConfig = new ConfigFile(this, "permissions.yml");

        try {
            createManagers();
        } catch (Exception ex) {
            haltServer(ex.getMessage(), ex);
            return;
        }

        getServer().getServicesManager().register(UnitedLanguageService.class, new UnitedLandsLanguageService(), this, ServicePriority.Highest);

        getLogger().info("UnitedLands initialized.");
    }

    @Override
    public void onDisable() {
        runShutdownStep("new day scheduler", () -> {
            if (newDayScheduler != null)
                newDayScheduler.stopScheduler();
        });
        runShutdownStep("chat channels", () -> {
            if (ChatChannelManager.instance() != null)
                ChatChannelManager.instance().shutdown();
        });
        runShutdownStep("map renderer", () -> {
            if (IntegrationManager.instance() != null)
                IntegrationManager.instance().getMapRenderer().shutdown();
        });
        runShutdownStep("integrations", () -> {
            if (IntegrationManager.instance() != null)
                IntegrationManager.instance().shutdown();
        });
        runShutdownStep("playtime", () -> {
            if (PlaytimeManager.instance() != null && UnitedLandsDataManager.instance() != null)
                PlaytimeManager.instance().endAllSessions();
        });
        runShutdownStep("database", () -> {
            var dataManager = UnitedLandsDataManager.instance();
            if (dataManager != null && dataManager.getDatabaseManager() != null)
                dataManager.getDatabaseManager().close();
        });
    }

    public void haltServer(String reason, Throwable cause) {
        getLogger().severe("**************************************************************");
        getLogger().severe("UnitedLands could not start: " + reason);
        getLogger().severe("The server is shutting down so that it never runs with unprotected land or a broken economy.");
        getLogger().severe("Fix the problem above and start the server again.");
        getLogger().severe("**************************************************************");
        if (cause != null)
            getLogger().log(Level.SEVERE, "Cause:", cause);

        getServer().getPluginManager().disablePlugin(this);
        Bukkit.shutdown();
    }

    private void runShutdownStep(String name, Runnable step) {
        try {
            step.run();
        } catch (Exception ex) {
            getLogger().severe("Error while shutting down " + name + ": " + ex.getMessage());
        }
    }

    private void createManagers() {

        new PermissionManager();
        new GeopolAttributeManager();
        new UnitedLandsDataManager();
        new DisplayManager();
        new ConfirmationManager();
        new PlayerCacheManager();
        new PlaytimeManager();
        new UnitedLandsEconomyManager();
        new ChatChannelManager();
        new IntegrationManager();
        new FlightManager();
        new TitleManager();

        newDayScheduler = new NewDayScheduler();
    }

    public static UnitedLands instance() {
        return instance;
    }

    public static Executor mainThreadExecutor() {
        return MAIN_THREAD_EXECUTOR;
    }

    private static final Executor MAIN_THREAD_EXECUTOR = task -> {
        if (instance != null && instance.isEnabled())
            Bukkit.getScheduler().runTask(instance, task);
    };

    public ConfigFile getPermissionConfig() {
        return permissionConfig;
    }

    public NewDayScheduler getNewDayScheduler() {
        return newDayScheduler;
    }

}
