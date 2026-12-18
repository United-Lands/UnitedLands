package org.unitedlands.unitedlands.classes.configs;

import java.util.List;

import org.bukkit.Material;
import org.bukkit.entity.EntityType;

import org.unitedlands.annotations.UnitedConfig;
import org.unitedlands.annotations.UnitedSection;
import org.unitedlands.annotations.UnitedSetting;
import org.unitedlands.registrars.config.UnitedConfigHandler;
import org.unitedlands.registrars.config.UnitedConfigs;
import org.unitedlands.registrars.config.UnitedDynamicSection;
import org.unitedlands.unitedlands.classes.PlotTypeBehavior;
import org.unitedlands.unitedlands.classes.PlotTypeFlag;

@UnitedConfig(file = "config.yml") 
public interface UnitedLandsConfig extends UnitedConfigHandler {
    static UnitedLandsConfig get() { return UnitedConfigs.get(UnitedLandsConfig.class); } // Pflicht

    @UnitedSection(key = "mysql")
    MysqlSettings mysql();

    @UnitedSection(key = "general")
    GeneralSettings general();

    @UnitedSection (key = "economy")
    EconomySettings economy();

    @UnitedSection (key = "import")
    ImportSettings importSetting();

    @UnitedSection (key = "world-bounds")
    WorldBoundsSettings worldBounds();

    @UnitedSection (key = "map-rendering")
    UnitedDynamicSection<MapRenderSettings> mapRendering();

    @UnitedSection(key = "geopol-attribute-defaults")
    DefaultGeopolAttributes geopolAttributeDefaults();
    
    @UnitedSection(key = "color-placeholders")
    ColorPlaceholders colorPlaceholders();

    @UnitedSection (key = "protection")
    ProtectionSettings protection();

    @UnitedSection (key = "settlement-chunks")
    UnitedDynamicSection<SettlementChunkSettings> settlementChunks();

    @UnitedSection (key = "map-info-boxes")
    MapInfoBoxes mapInfoBoxes();

    @UnitedSection (key = "discord")
    DiscordSettings discord();

    record MapRenderSettings(
        @UnitedSetting(key = "fill",    def = "0")  int     fill,
        @UnitedSetting(key = "stroke",  def = "0")  int     stroke,
        @UnitedSetting(key = "width",   def = "1")  int     width,
        @UnitedSetting(key = "dash",    def = "0")  String  dash
    ) {}

    record MysqlSettings(
            @UnitedSetting(key = "host",     def = "localhost")     String host,
            @UnitedSetting(key = "port",     def = "3306")          int    port,
            @UnitedSetting(key = "username", def = "unitedlands")   String username,
            @UnitedSetting(key = "password", def = "unitedlands")   String password,
            @UnitedSetting(key = "database", def = "unitedlands")   String database,
            @UnitedSetting(key = "use-ssl", def = "true")           boolean useSsl,
            @UnitedSetting(key = "reset-database-on-start", def = "false") boolean resetDatabaseOnStart
    ) {}


    record GeneralSettings(
        @UnitedSetting(key = "worlds")                                  List<String>   worlds,
        @UnitedSection(key = "new-day")                                 NewDaySettings newDay,
        @UnitedSetting(key = "playtime-record-threshold", def = "60")                       long    playtimeRecordThreshold,
        @UnitedSetting(key = "protect-unclaimed-land", def = "false")                       boolean protectUnclaimedLand,
        @UnitedSetting(key = "allow-settlement-claims-outside-home-region", def = "true")   boolean allowSettlementClaimsOutsideHomeRegion,
        @UnitedSetting(key = "prevent-hunger-in-settlement", def = "true")                  boolean preventHungerInSettlement,
        @UnitedSetting(key = "max-tag-length", def = "8")                                   int     maxTagLength,
        @UnitedSetting(key = "max-name-length", def = "255")                                int     maxNameLength,
        @UnitedSetting(key = "max-board-length", def = "200")                               int     maxBoardLength,
        @UnitedSetting(key = "max-title-length", def = "24")                                int     maxTitleLength,
        @UnitedSetting(key = "max-honorific-length", def = "24")                            int     maxHonorificLength,
        @UnitedSetting(key = "confirmation-timeout", def = "60")                            int     confirmationTimeout,
        @UnitedSetting(key = "languages")                                                   List<String> languages,
        @UnitedSection(key = "flight")                                 FlightSettings flight
    ) {}

    record NewDaySettings(
            @UnitedSetting(key = "use-interval",     def = "false")  boolean useInterval,
            @UnitedSetting(key = "interval-seconds", def = "3600")   int     intervalSeconds,
            @UnitedSetting(key = "new-day-time",     def = "12:00")  String  newDayTime,
            @UnitedSection(key = "ulcinc")                           ULCINC  ulcinc
    ) {}

    record FlightSettings(
            @UnitedSetting(key = "enabled", def = "false")          boolean         enabled,
            @UnitedSetting(key = "check-interval", def = "2")       int             checkInterval,
            @UnitedSetting(key = "permissions")                     List<String>    permissions,
            @UnitedSetting(key = "any-settlement-override-permission")  List<String>  anySettlementOverridePermissions,
            @UnitedSetting(key = "wilderness-override-permission")  List<String>    wildernessOverridePermissions,
            @UnitedSetting(key = "dimension-override-permission")  List<String>    dimensionOverridePermissions
    ) { }

    record EconomySettings(
        @UnitedSection (key = "taxes") UnitedDynamicSection<TaxSettings> taxes,
        @UnitedSection (key = "costs") CostSettings                      costs,
        @UnitedSetting (key = "require-bank-plot", def = "false") boolean requireBankPlot,
        @UnitedSetting (key = "new-player-balance", def = "5000") int     newPlayerBalance
    ) { }

    record TaxSettings(
        @UnitedSetting(key = "min-percent",   def = "0.0") double minPercent, 
        @UnitedSetting(key = "max-percent",   def = "25.0") double maxPercent
    ) { }

    public record GeopolAttributeDefaults(
        @UnitedSetting(key = "start-value",     def = "0") double startValue, 
        @UnitedSetting(key = "daily-change-floor",   def = "0") double dailyChangeFloor, 
        @UnitedSetting(key = "daily-change-ceiling", def = "0") double dailyChangeCeiling, 
        @UnitedSetting(key = "daily-change",    def = "0") double dailyChange,
        @UnitedSetting(key = "lower-is-better")        Boolean lowerIsBetter
    ) { }

    record ImportSettings(
        @UnitedSetting(key = "scale",   def = "1")      double  scale, 
        @UnitedSetting(key = "offset-x",   def = "0")   int     offsetX, 
        @UnitedSetting(key = "offset-y",   def = "0")   int     offsetY
    ) {}

    record WorldBoundsSettings(
        @UnitedSetting(key = "min-x",   def = "0")   int     minX,
        @UnitedSetting(key = "min-z",   def = "0")   int     minZ,
        @UnitedSetting(key = "max-x",   def = "0")   int     maxX,
        @UnitedSetting(key = "max-z",   def = "0")   int     maxZ
    ) {}

    record CostSettings(
        @UnitedSection (key = "settlement") SettlementCostSettings  settlement,        
        @UnitedSection (key = "country")    CountryCostSettings     country
    ) {}

    record SettlementCostSettings(
        @UnitedSetting(key = "create",                      def = "8000")   int     createCosts, 
        @UnitedSetting(key = "bankruptcy-stop-threshold",   def = "10000")  int     bankruptcyStopThreshold, 
        @UnitedSetting(key = "bankruptcy-grace-period",     def = "259195") long    bankruptcyGracePeriod, 
        @UnitedSetting(key = "plot-claim-base",             def = "48")     int     plotClaimBaseCosts, 
        @UnitedSetting(key = "plot-claim-cost-formula",     def = "base")   String  plotClaimCostFormula, 
        @UnitedSetting(key = "plot-upkeep-base",            def = "3")      int     plotUpkeepBaseCosts, 
        @UnitedSetting(key = "upkeep-per-plot-formula", def = "base")       String  upkeepPerPlotFormula 
    ) {}

    record CountryCostSettings(
        @UnitedSetting(key = "create",                      def = "80000")  int     createCosts, 
        @UnitedSetting(key = "bankruptcy-stop-threshold",   def = "10000")  int     bankruptcyStopThreshold, 
        @UnitedSetting(key = "bankruptcy-grace-period",     def = "259195") long    bankruptcyGracePeriod, 
        @UnitedSetting(key = "region-claim-base",           def = "8000")   int     regionClaimBaseCosts, 
        @UnitedSetting(key = "region-claim-cost-formula",   def = "base")   String  regionClaimCostFormula, 
        @UnitedSetting(key = "region-upkeep-base",          def = "250")    int     regionUkeepBaseCosts, 
        @UnitedSetting(key = "region-upkeep-formula",       def = "base")   String  regionUpkeepFormula 
    ) {}

    record DefaultGeopolAttributes(
        @UnitedSection(key = "settlement") UnitedDynamicSection<GeopolAttributeDefaults> settlement,         
        @UnitedSection(key = "country") UnitedDynamicSection<GeopolAttributeDefaults> country 
    ) { }

    record ColorPlaceholders(
        @UnitedSetting(key = "body",   def = "#FFFFFF")   String  body, 
        @UnitedSetting(key = "label",   def = "#FFFFFF")   String  label, 
        @UnitedSetting(key = "warn",   def = "#FFFFFF")   String  warn, 
        @UnitedSetting(key = "error",   def = "#FFFFFF")   String  error, 
        @UnitedSetting(key = "success",   def = "#FFFFFF")   String  success, 
        @UnitedSetting(key = "primary",   def = "#FFFFFF")   String  primary, 
        @UnitedSetting(key = "secondary",   def = "#FFFFFF")   String  secondary, 
        @UnitedSetting(key = "tertiary",   def = "#FFFFFF")   String  tertiary
    ) { }

    record ProtectionSettings(
        @UnitedSetting (key = "containers")     List<String> containers,
        @UnitedSetting (key = "container-tags") List<String> containerTags,
        @UnitedSetting (key = "use-blocks")     List<String> useBlocks,
        @UnitedSetting (key = "use-block-tags") List<String> useBlockTags,
        @UnitedSetting (key = "switch-tags")    List<String> switchTags,
        @UnitedSetting (key = "switch-blocks")  List<String> switchBlocks,
        @UnitedSetting (key = "interact")       List<String> interact,
        @UnitedSetting (key = "monsters")       List<String> monsters,
        @UnitedSetting (key = "animals")        List<String> animals

    ) {}

    public record SettlementChunkSettings(
        @UnitedSetting(key = "map-icon",            def = "+")  String  mapIcon, 
        @UnitedSetting(key = "map-icon-color",      def = "§f") String  mapIconColor, 
        @UnitedSetting(key = "max-per-settlement",  def = "-1") int     maxPerSettlement,
        @UnitedSetting(key = "required-permission", def = "")   String  requiredPermission,
        @UnitedSetting(key = "set-cost",            def = "0")  int     setCost,
        @UnitedSection(key = "permissions")                     PlotTypePermissionSettings permissions,
        @UnitedSection(key = "flags")                           PlotTypeFlagSettings       flags,
        @UnitedSection(key = "restrictions")                    PlotTypeRestrictionSettings restrictions,
        @UnitedSetting(key = "behaviors")                       List<PlotTypeBehavior>     behaviors
    ) {}

    public record PlotTypeRestrictionSettings(
        @UnitedSetting(key = "exempt")              List<String>        exempt,
        @UnitedSection(key = "break")               BlockRestrictionSettings breakRestriction,
        @UnitedSection(key = "place")               BlockRestrictionSettings placeRestriction,
        @UnitedSetting(key = "interact-entities")   List<EntityType>    interactEntities
    ) {}

    public record BlockRestrictionSettings(
        @UnitedSetting(key = "materials")   List<Material>  materials,
        @UnitedSetting(key = "tags")        List<String>    tags
    ) {}

    public record PlotTypePermissionSettings(
        @UnitedSetting(key = "break")       List<String> breakPermissions,
        @UnitedSetting(key = "place")       List<String> placePermissions,
        @UnitedSetting(key = "container")   List<String> containerPermissions,
        @UnitedSetting(key = "switch")      List<String> switchPermissions,
        @UnitedSetting(key = "block-use")   List<String> blockUsePermissions,
        @UnitedSetting(key = "interact")    List<String> interactPermissions
    ) {}

    public record PlotTypeFlagSettings(
        @UnitedSetting(key = "pvp",         def = "inherit") PlotTypeFlag pvp,
        @UnitedSetting(key = "monsters",    def = "inherit") PlotTypeFlag monsters,
        @UnitedSetting(key = "animals",     def = "inherit") PlotTypeFlag animals,
        @UnitedSetting(key = "fire",        def = "inherit") PlotTypeFlag fire,
        @UnitedSetting(key = "explosions",  def = "inherit") PlotTypeFlag explosions
    ) {}


    public record ULCINC(
        @UnitedSetting(key = "smoothing-days", def = "14") int smoothingDays,
        @UnitedSection(key = "economy-weights") ULCINCEconomyWeights economyWeights,       
        @UnitedSection(key = "geography-weights") ULCINCGeographyWeights geographyWeights
    ) {}

    public record ULCINCEconomyWeights(
        @UnitedSetting(key = "income", def = "0.5") double income, 
        @UnitedSetting(key = "wealth", def = "0.5") double wealth
    ) {}

    public record ULCINCGeographyWeights(
        @UnitedSetting(key = "settlement", def = "0.75") double settlement, 
        @UnitedSetting(key = "region",     def = "0.75") double region
    ) {}

    public record MapInfoBoxes(
        @UnitedSetting(key = "settlement", def = "<div></div>") String settlement,
        @UnitedSetting(key = "country",     def = "<div></div>") String country
    ) {}

    public record DiscordSettings(
        @UnitedSetting(key = "webhook-url",  def = "")   String webhookUrl,
        @UnitedSetting(key = "no-value",     def = "-")  String noValue,
        @UnitedSection(key = "ping-roles")               DiscordPingRoles pingRoles,
        @UnitedSection(key = "removal-causes")           DiscordRemovalCauses removalCauses,
        @UnitedSection(key = "embeds")                   DiscordEmbeds embeds
    ) {}

    public record DiscordPingRoles(
        @UnitedSetting(key = "geopol-info",      def = "") String geopolInfo,
        @UnitedSetting(key = "geopol-financial", def = "") String geopolFinancial,
        @UnitedSetting(key = "geopol-claims",    def = "") String geopolClaims
    ) {}

    public record DiscordRemovalCauses(
        @UnitedSetting(key = "player",     def = "Disbanded")           String player,
        @UnitedSetting(key = "admin",      def = "Removed by an admin") String admin,
        @UnitedSetting(key = "bankruptcy", def = "Bankruptcy")          String bankruptcy,
        @UnitedSetting(key = "war",        def = "War")                 String war,
        @UnitedSetting(key = "plugin",     def = "Removed")             String plugin
    ) {}

    public record DiscordEmbeds(
        @UnitedSetting(key = "settlement-created",   def = "") String settlementCreated,
        @UnitedSetting(key = "settlement-bankrupt",  def = "") String settlementBankrupt,
        @UnitedSetting(key = "settlement-removed",   def = "") String settlementRemoved,
        @UnitedSetting(key = "settlement-merged",    def = "") String settlementMerged,
        @UnitedSetting(key = "country-created",      def = "") String countryCreated,
        @UnitedSetting(key = "country-bankrupt",     def = "") String countryBankrupt,
        @UnitedSetting(key = "country-removed",      def = "") String countryRemoved,
        @UnitedSetting(key = "country-merged",       def = "") String countryMerged,
        @UnitedSetting(key = "region-claim-started", def = "") String regionClaimStarted,
        @UnitedSetting(key = "region-claimed",       def = "") String regionClaimed
    ) {}
}