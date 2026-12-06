package org.unitedlands.unitedlands.commands.handlers.settlement;

import org.unitedlands.unitedlands.utils.NameUtils;
import java.math.BigDecimal;
import java.util.List;
import java.util.Objects;

import org.bukkit.Location;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.unitedlands.annotations.UnitedSubCommand;
import org.unitedlands.unitedlands.classes.Citizen;
import org.unitedlands.unitedlands.classes.Confirmation;
import org.unitedlands.unitedlands.classes.Coordinates;
import org.unitedlands.unitedlands.classes.commandhandlers.SettlementCommandHandler;
import org.unitedlands.unitedlands.classes.configs.UnitedLandsConfig;
import org.unitedlands.unitedlands.classes.events.settlement.SettlementPreCreateEvent;
import org.unitedlands.unitedlands.managers.UnitedLandsEconomyManager;
import org.unitedlands.unitedlands.managers.UnitedLandsDataManager;
import org.unitedlands.unitedlands.utils.CoordinateUtils;
import org.unitedlands.utils.United;

@UnitedSubCommand(
    parent          = CmdSettlement.class,
    name            = "create",
    description     = "Creates a new settlement",
    usage           = "/settlement create <settlement_name>",
    playerOnly      = true
)
public class CmdSettlementCreate extends SettlementCommandHandler {

    @Override
    public List<String> handleTab(CommandSender sender, String[] args) {
        return null;
    }

    @Override
    public void handleCommand(CommandSender sender, String[] args) {

        if (args.length != 1) {
            sendUsage(sender);
            return;
        }

        var player = (Player) sender;
        var citizen = getCitizen(player);
        if (citizen == null)
            return;

        var spawn = player.getLocation();

        if (!UnitedLandsConfig.get().general().worlds().contains(spawn.getWorld().getName())) {
            United.messenger().send(player, "general-errors.wrong-world");
            return;
        }

        if (!NameUtils.checkSettlementName(player, args[0], null))
            return;
        var chunkCoords = CoordinateUtils.locationToChunkCoordinates(spawn);

        if (!checkCreate(player, citizen, chunkCoords, args[0], spawn))
            return;

        var confirmTitle = United.messenger().get("player.settlement.create.confirm",
                        args[0].replace("_", " "),
                        UnitedLandsEconomyManager.instance().format(UnitedLandsConfig.get().economy().costs().settlement().createCosts()));

        var region = UnitedLandsDataManager.instance().getRegion(CoordinateUtils.locationToChunkCenterCoordinates(spawn));
        var warnedCountry = region != null ? region.getCountry() : null;
        if (warnedCountry != null) {
            var countryWarning = United.messenger().get("player.settlement.create.country-warning", warnedCountry.getCleanName());
            confirmTitle += "<br><br>" + countryWarning;
        }

        var confirmation = new Confirmation("settlement");
        confirmation.setValidator(() -> {
            if (!checkCreate(player, citizen, chunkCoords, args[0], spawn) ||!NameUtils.checkSettlementName(player, args[0], null))
                return false;
            var currentCountry = region != null ? region.getCountry() : null;
            if (!Objects.equals(warnedCountry, currentCountry)) {
                United.messenger().send(player, "confirmation.conditions-changed");
                return false;
            }
            return true;
        });
        confirmation.setRunnable(() -> {

            var settlement = UnitedLandsDataManager.instance().createSettlement(args[0], chunkCoords, spawn, region, citizen);

            United.messenger().send(player, "player.settlement.create.player-message", settlement.getCleanName());
            United.messenger().broadcast("player.settlement.create.broadcast-message", 
                player.getName(), 
                settlement.getCleanName(), 
                settlement.hasRegion() ? settlement.getRegion().getCleanName() : "-", 
                settlement.hasCountry() ? settlement.getCountry().getCleanName() : "-"
            );
        })
                .setTitle(confirmTitle)
                .setSender(player)
                .setReceiver(player)
                .send();
    }

    private boolean checkCreate(Player player, Citizen citizen, Coordinates chunkCoords, String name, Location spawn) {

        if (citizen.hasSettlement()) {
            United.messenger().send(player, "player.settlement.create.already-in-settlement", citizen.getSettlement().getCleanName());
            return false;
        }

        if (UnitedLandsDataManager.instance().getSettlementChunk(chunkCoords) != null) {
            United.messenger().send(player, "player.settlement.create.already-claimed");
            return false;
        }

        var costs = UnitedLandsConfig.get().economy().costs().settlement().createCosts();
        if (!UnitedLandsEconomyManager.instance().has(citizen.getUuid(), BigDecimal.valueOf(costs))) {
            United.messenger().send(player, "general-errors.no-funds-player", UnitedLandsEconomyManager.instance().format(costs));
            return false;
        }

        var preEvent = new SettlementPreCreateEvent(player, name, chunkCoords, spawn);
        preEvent.callEvent();
        if (preEvent.isCancelled()) {
            if (preEvent.getCancelMessage() != null)
                United.messenger().send(player, "general-errors.action-blocked", preEvent.getCancelMessage());
            return false;
        }

        return true;
    }

}
