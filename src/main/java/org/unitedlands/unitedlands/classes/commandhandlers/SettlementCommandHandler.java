package org.unitedlands.unitedlands.classes.commandhandlers;

import java.util.List;
import java.util.Objects;

import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.unitedlands.registrars.command.UnitedCommandExecutor;
import org.unitedlands.unitedlands.classes.Citizen;
import org.unitedlands.unitedlands.classes.Settlement;
import org.unitedlands.unitedlands.classes.configs.UnitedLandsConfig;
import org.unitedlands.unitedlands.classes.events.settlement.SettlementPreMergeEvent;
import org.unitedlands.unitedlands.managers.PermissionManager;
import org.unitedlands.unitedlands.managers.UnitedLandsDataManager;
import org.unitedlands.unitedlands.managers.UnitedLandsEconomyManager;
import org.unitedlands.unitedlands.utils.PolygonUtils;
import org.unitedlands.utils.United;
import org.unitedlands.unitedlands.utils.PreActionUtils;

public class SettlementCommandHandler implements UnitedCommandExecutor {

    public record SettlementCommandHandlerContext(Player player, Citizen citizen,
            Settlement settlement) {
    }

    @Override
    public void handleCommand(CommandSender arg0, String[] arg1) {

    }

    @Override
    public List<String> handleTab(CommandSender arg0, String[] arg1) {
        return null;
    }

    protected SettlementCommandHandlerContext validate(CommandSender sender, String permission) {
        return validate(sender, permission, false);
    }

    protected SettlementCommandHandlerContext validate(CommandSender sender, String permission, boolean allowBankrupt) {

        var player = (Player) sender;
        
        if (!UnitedLandsConfig.get().general().worlds().contains(player.getLocation().getWorld().getName())) {
            United.messenger().send(player, "general-errors.wrong-world");
            return null;
        }
        
        var citizen = getCitizen(player);
        if (citizen == null)
            return null;
        var settlement = getCitizenSettlement(citizen);
        if (settlement == null)
            return null;

        if (!allowBankrupt && settlement.isBankrupt()) {
            United.messenger().send(player, "general-errors.settlement-bankrupt");
            return null;
        }

        if (permission != null)
            if (!hasPermission(permission, citizen))
                return null;

        return new SettlementCommandHandlerContext(player, citizen, settlement);
    }

    protected boolean revalidate(SettlementCommandHandlerContext context, String permission) {
        return revalidate(context, permission, false);
    }

    protected boolean revalidate(SettlementCommandHandlerContext context, String permission, boolean allowBankrupt) {

        var settlement = context.settlement();
        if (UnitedLandsDataManager.instance().getSettlement(settlement.getUuid()) != settlement
                || !settlement.equals(context.citizen().getSettlement())) {
            United.messenger().send(context.player(), "confirmation.conditions-changed");
            return false;
        }

        if (!allowBankrupt && settlement.isBankrupt()) {
            United.messenger().send(context.player(), "general-errors.settlement-bankrupt");
            return false;
        }

        if (permission != null && !hasPermission(permission, context.citizen()))
            return false;

        return true;
    }

    protected Citizen getCitizen(Player player) {
        var citizen = UnitedLandsDataManager.instance().getCitizen(player);
        if (citizen == null) {
            United.messenger().send(player, "general-errors.no-citizen-data", player.getName());
            return null;
        }
        return citizen;
    }

    protected Settlement getCitizenSettlement(Citizen citizen) {
        if (citizen.getSettlement() == null) {
            United.messenger().send((Player) citizen.getPlayer(), "general-errors.not-in-settlement");
            return null;
        }
        return citizen.getSettlement();
    }

    protected boolean checkMerge(Player player, Settlement prevailing, Settlement merging) {

        var dataManager = UnitedLandsDataManager.instance();
        if (dataManager.getSettlement(prevailing.getUuid()) != prevailing) {
            United.messenger().send(player, "general-errors.settlement-not-found", prevailing.getName());
            return false;
        }
        if (dataManager.getSettlement(merging.getUuid()) != merging) {
            United.messenger().send(player, "general-errors.settlement-not-found", merging.getName());
            return false;
        }

        if (prevailing.equals(merging)) {
            United.messenger().send(player, "player.merge.cannot-merge-self");
            return false;
        }

        if (merging.isCapital()) {
            United.messenger().send(player, "player.settlement.merge.is-capital", merging.getCleanName());
            return false;
        }

        if (prevailing.getMayor() == null || merging.getMayor() == null) {
            United.messenger().send(player, "player.merge.target-is-npc");
            return false;
        }

        if (UnitedLandsEconomyManager.instance().hasNegativeBalance(prevailing.getUuid())) {
            United.messenger().send(player, "general-errors.merge-negative-balance", prevailing.getCleanName());
            return false;
        }
        if (UnitedLandsEconomyManager.instance().hasNegativeBalance(merging.getUuid())) {
            United.messenger().send(player, "general-errors.merge-negative-balance", merging.getCleanName());
            return false;
        }

        if (merging.hasRegion()) {
            if (prevailing.hasRegion()) {
                // Check same region and region adjecency
                if (!prevailing.getRegion().equals(merging.getRegion())) {
                    if (!PolygonUtils.sharesVertex(prevailing.getRegion().getPolygon(), merging.getRegion().getPolygon())) {
                        United.messenger().send(player, "player.merge.target-not-adjacent");
                        return false;
                    }
                }
            } else {
                // A region settlement can't merge witha regionless settlement
                United.messenger().send(player, "player.merge.target-not-in-region");
                return false;
            }
        } else {
            if (prevailing.hasRegion()) {
                United.messenger().send(player, "player.merge.target-in-region");
                return false;
            }
        }

        if (!Objects.equals(prevailing.getCountryUuid(), merging.getCountryUuid())) {
            United.messenger().send(player, "player.merge.country-mismatch");
            return false;
        }

        return PreActionUtils.call(new SettlementPreMergeEvent(prevailing, merging, player));
    }

    protected boolean hasPermission(String permission, Citizen citizen) {
        if (!PermissionManager.instance().hasRankPermission(permission, citizen)) {
            United.messenger().send((Player) citizen.getPlayer(), "general-errors.no-settlement-permission", permission);
            return false;
        }
        return true;
    }

}
