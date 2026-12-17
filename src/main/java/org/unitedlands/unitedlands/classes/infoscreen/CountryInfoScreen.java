package org.unitedlands.unitedlands.classes.infoscreen;

import org.bukkit.entity.Player;
import org.unitedlands.unitedlands.utils.ColorUtils;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.List;
import org.unitedlands.unitedlands.classes.Country;
import org.unitedlands.unitedlands.classes.Region;
import org.unitedlands.unitedlands.classes.ULCINCRecord;

import org.unitedlands.unitedlands.managers.TitleManager;
import org.unitedlands.unitedlands.managers.UnitedLandsDataManager;
import org.unitedlands.unitedlands.managers.UnitedLandsEconomyManager;
import org.unitedlands.unitedlands.utils.CostUtils;
import org.unitedlands.utils.United;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.HoverEvent;

public class CountryInfoScreen extends InfoScreen {

    public CountryInfoScreen(Country country, ULCINCRecord lastULCINC, Player player) {

        var header = buildHeader(country.getDisplayName());
        addComponent("header", header);

        addComponent(player, "board", "info-screens.country.board",
                country.getBoard() != null ? ColorUtils.escapeMiniMessage(country.getBoard()) : "/country set board [msg]");

        addComponent(player, "founded", "info-screens.country.founded",
                new SimpleDateFormat("dd-MM-yyyy HH:mm").format(country.getFoundingTimestamp()),
                country.getFounderName() != null ? country.getFounderName() : "-");

        addComponent(player, "leader", "info-screens.country.leader",
                country.getLeader() != null ? country.getLeader().getName() : "-");

        addComponent(player, "capital", "info-screens.country.capital",
                country.getCapital() != null ? country.getCapital().getCleanName() : "-");

        var areaComponent = United.miniMessage().get().deserialize(United.messenger().get(player, "info-screens.country.area",
                String.valueOf(country.getRegionCount()),
                String.format("%,.0f", country.getArea())))
                .hoverEvent(
                        HoverEvent.showText(
                                Component.text(
                                        String.join(", ", country.getRegions().stream().map(Region::getCleanName).toList()))));
        addComponent("area", areaComponent);

        if (!country.getClaimedTitles().isEmpty()) {
            var titleManager = TitleManager.instance();
            var activeTitles = titleManager.getActiveTitles(country);
            List<String> titleEntries = new ArrayList<>();
            for (var title : titleManager.sortByTier(country.getClaimedTitles())) {
                var tier = titleManager.getTitleTier(title);
                if (tier < 0)
                    continue;
                var path = activeTitles.contains(title) ? "info-screens.country.title-equipped"
                        : "info-screens.country.title-claimed";
                titleEntries.add(United.messenger().get(player, path, titleManager.getTitleName(title),
                        title, String.valueOf(tier)));
            }
            if (!titleEntries.isEmpty())
                addComponent(player, "titles", "info-screens.country.titles",
                        String.join(United.messenger().get(player, "info-screens.country.title-separator"),
                                titleEntries));
        }

        addComponent(player, "balance", "info-screens.country.balance",
                UnitedLandsEconomyManager.instance().format(UnitedLandsEconomyManager.instance().getBalance(country.getUuid())),
                UnitedLandsEconomyManager.instance().format(CostUtils.getCountryUpkeep(country)));

        var ongoingClaims = UnitedLandsDataManager.instance().getRegionClaimsOngoing(country);
        if (ongoingClaims.size() > 0) {
            List<String> claimsList = new ArrayList<>();
            for (var claim : ongoingClaims)
                claimsList.add("<red>" + claim.getCleanName() + "</red> ("
                        + United.formatter().formatDuration(claim.getClaimEndTime() - System.currentTimeMillis()) + ")");

            addComponent("claims", United.miniMessage().get().deserialize(United.messenger().get(player, "info-screens.country.claims", String.join(", ", claimsList))));
        }

        if (lastULCINC != null) {
            addComponent(player, "ulcinc", "info-screens.country.ulcinc",
                 String.format("%.1f", lastULCINC.getSmoothedTotalIndex()),
                 String.format("%.1f", lastULCINC.getActivityIndex()),
                 String.format("%.1f", lastULCINC.getEconomyIndex()),
                 String.format("%.1f", lastULCINC.getMilitaryIndex()),
                 String.format("%.1f", lastULCINC.getGeographicIndex())
            );
        }

        // var metadata = country.getMetadata();

        // if (metadata != null && !metadata.isEmpty()) {

        //     var metaDataWrapper = United.messenger().get("info-screens.country.metadata");

        //     List<String> fields = new ArrayList<>();
        //     for (var m : metadata.values()) {
        //         if (!m.showInScreens())
        //             continue;
        //         if (m.getValue() == null)
        //             continue;
        //         var field = "<bold>" + m.getLabel() + "</bold>: ";
        //         if (m instanceof StringMetaDataField typedData) {
        //             field += typedData.getValue();
        //         } else if (m instanceof IntegerMetaDataField typedData) {
        //             field += typedData.getValue();
        //         } else if (m instanceof LongMetaDataField typedData) {
        //             field += typedData.getValue();
        //         } else if (m instanceof FloatMetaDataField typedData) {
        //             field += String.format("%.2f", typedData.getValue());
        //         } else if (m instanceof DoubleMetaDataField typedData) {
        //             field += String.format("%.2f", typedData.getValue());
        //         } else if (m instanceof BooleanMetaDataField typedData) {
        //             field += typedData.getValue() ? "Yes" : "No";
        //         }
        //         fields.add(field);
        //     }

        //     if (!fields.isEmpty()) {
        //         var finalMetaDataString = metaDataWrapper.replace("{metadata}",
        //                 String.join("<dark_gray> | </dark_gray>", fields));
        //         var metadataComponent = United.miniMessage().get().deserialize(finalMetaDataString);
        //         addComponent("metadata", metadataComponent);
        //     }
        // }
    }

}
