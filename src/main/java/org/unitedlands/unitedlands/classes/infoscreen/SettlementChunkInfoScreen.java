package org.unitedlands.unitedlands.classes.infoscreen;

import org.bukkit.entity.Player;
import java.text.SimpleDateFormat;
import org.unitedlands.unitedlands.classes.Citizen;
import org.unitedlands.unitedlands.classes.LocationMembership;
import org.unitedlands.unitedlands.classes.SettlementChunk;

import org.unitedlands.unitedlands.managers.UnitedLandsEconomyManager;

public class SettlementChunkInfoScreen extends InfoScreen {

    public SettlementChunkInfoScreen(SettlementChunk chunk, Player player) {

        var header = buildHeader(chunk.getCoordinates().toCleanString());
        addComponent("header", header);

        addComponent(player, "type",
                "info-screens.settlement-chunk.type",
                chunk.getChunkType() != null ? chunk.getChunkType() : common(player, "none"));

        addComponent(player, "owner",
                "info-screens.settlement-chunk.owner",
                chunk.getOwner() != null ? chunk.getOwner().getName() : "-",
                new SimpleDateFormat("dd-MM-yyyy HH:mm").format(chunk.getClaimTimestamp()));

        var trusted = String.join(", ", chunk.getTrustList().stream().map(Citizen::getName).toList());

        addComponent(player, "trusted",
                "info-screens.settlement-chunk.trusted",
                trusted.isEmpty() ? "-" : trusted);

        var forsale =chunk.isForSale() ? "<green>" + common(player, "value-yes") + "</green>" : "<red>" + common(player, "value-no") + "</red>";
        var price = chunk.isForSale() ? "<white>" + UnitedLandsEconomyManager.instance().format(chunk.getSalePrice()) + "</white>" : "-";

        addComponent(player, "sale",
                "info-screens.settlement-chunk.sale",
                forsale, price);

        var pvp = toggle(player, chunk.allowPvp(), "pvp");
        var mobs = toggle(player, chunk.allowMonsters(), "monsters");
        var animals = toggle(player, chunk.allowAnimals(), "animals");
        var fire = toggle(player, chunk.allowFire(), "fire");
        var explosions = toggle(player, chunk.allowExplosions(), "explosions");

        addComponent(player, "toggles",
                "info-screens.settlement-chunk.toggles",
                pvp, mobs, animals, fire, explosions);

        addComponent(player, "perm1",
                "info-screens.settlement-chunk.perm-1",
                LocationMembership.toInfoScreenString(chunk.getBreakPermissions()),
                LocationMembership.toInfoScreenString(chunk.getPlacePermissions()),
                LocationMembership.toInfoScreenString(chunk.getContainerPermissions()));

        addComponent(player, "perm2",
                "info-screens.settlement-chunk.perm-2",
                LocationMembership.toInfoScreenString(chunk.getSwitchPermissions()),
                LocationMembership.toInfoScreenString(chunk.getBlockUsePermissions()),
                LocationMembership.toInfoScreenString(chunk.getInteractPermissions()));

    }

}
