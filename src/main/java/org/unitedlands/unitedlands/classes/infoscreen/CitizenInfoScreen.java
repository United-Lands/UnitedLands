package org.unitedlands.unitedlands.classes.infoscreen;

import org.bukkit.entity.Player;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.List;
import org.unitedlands.unitedlands.classes.Citizen;

import org.unitedlands.unitedlands.classes.metadata.BooleanMetaDataField;
import org.unitedlands.unitedlands.classes.metadata.DoubleMetaDataField;
import org.unitedlands.unitedlands.classes.metadata.FloatMetaDataField;
import org.unitedlands.unitedlands.classes.metadata.IntegerMetaDataField;
import org.unitedlands.unitedlands.classes.metadata.LongMetaDataField;
import org.unitedlands.unitedlands.classes.metadata.StringMetaDataField;
import org.unitedlands.unitedlands.managers.UnitedLandsEconomyManager;
import org.unitedlands.utils.United;

public class CitizenInfoScreen extends InfoScreen {

    public CitizenInfoScreen(Citizen citizen, Player player) {

        var header = buildHeader(citizen.getName());
        addComponent("header", header);

        var joinDate = new SimpleDateFormat("dd-MM-yyyy HH:mm").format(citizen.getJoined());
        var logonDate = new SimpleDateFormat("dd-MM-yyyy HH:mm").format(citizen.getLastLogon());

        addComponent(player, "registered",
                "info-screens.citizen.registered", joinDate, logonDate);

        addComponent(player, "settlement-country",
                "info-screens.citizen.country",
                citizen.getSettlement() != null ? citizen.getSettlement().getCleanName() : "-",
                citizen.getCountry() != null ? citizen.getCountry().getCleanName() : "-");

        addComponent(player, "settlement-ranks",
                "info-screens.citizen.settlement-ranks",
                citizen.getSettlementRanks());

        addComponent(player, "country-ranks",
                "info-screens.citizen.country-ranks",
                String.join(", ", citizen.getCountryRanks()));

        addComponent(player, "balance",
                "info-screens.citizen.balance",
                UnitedLandsEconomyManager.instance().format(UnitedLandsEconomyManager.instance().getBalance(citizen.getUuid())));

        var metadata = citizen.getMetadata();

        if (metadata != null && !metadata.isEmpty()) {

            List<String> fields = new ArrayList<>();
            for (var m : metadata.values()) {
                if (!m.showInScreens())
                    continue;
                if (m.getValue() == null)
                    continue;
                var field = "<bold>" + m.getLabel() + "</bold>: ";
                if (m instanceof StringMetaDataField typedData) {
                    field += typedData.getValue();
                } else if (m instanceof IntegerMetaDataField typedData) {
                    field += typedData.getValue();
                } else if (m instanceof LongMetaDataField typedData) {
                    field += typedData.getValue();
                } else if (m instanceof FloatMetaDataField typedData) {
                    field += String.format("%.2f", typedData.getValue());
                } else if (m instanceof DoubleMetaDataField typedData) {
                    field += String.format("%.2f", typedData.getValue());
                } else if (m instanceof BooleanMetaDataField typedData) {
                    field += common(player, typedData.getValue() ? "value-yes" : "value-no");
                }
                fields.add(field);
            }

            if (!fields.isEmpty()) {
                var finalMetaDataString = United.messenger().get(player, "info-screens.citizen.metadata",
                        String.join("<dark_gray> | </dark_gray>", fields));
                var metadataComponent = United.miniMessage().get().deserialize(finalMetaDataString);
                addComponent("metadata", metadataComponent);
            }

        }
    }

}
