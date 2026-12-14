package org.unitedlands.unitedlands.classes.commandhandlers;

import java.util.List;
import java.util.Objects;

import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.unitedlands.registrars.command.UnitedCommandExecutor;
import org.unitedlands.unitedlands.classes.Citizen;
import org.unitedlands.unitedlands.classes.Country;
import org.unitedlands.unitedlands.classes.Region;
import org.unitedlands.unitedlands.classes.events.country.CountryPreMergeEvent;
import org.unitedlands.unitedlands.classes.configs.UnitedLandsConfig;
import org.unitedlands.unitedlands.managers.PermissionManager;
import org.unitedlands.unitedlands.managers.UnitedLandsDataManager;
import org.unitedlands.unitedlands.managers.UnitedLandsEconomyManager;
import org.unitedlands.unitedlands.utils.PolygonUtils;
import org.unitedlands.utils.United;
import org.unitedlands.unitedlands.utils.PreActionUtils;

public class CountryCommandHandler implements UnitedCommandExecutor {

    public record CountryCommandHandlerContext(Player player, Citizen citizen,
            Country country) {
    }

    @Override
    public void handleCommand(CommandSender arg0, String[] arg1) {

    }

    @Override
    public List<String> handleTab(CommandSender arg0, String[] arg1) {
        return null;
    }

    protected CountryCommandHandlerContext validate(CommandSender sender, String permission) {

        var player = (Player) sender;

        if (!UnitedLandsConfig.get().general().worlds().contains(player.getLocation().getWorld().getName())) {
            United.messenger().send(player, "general-errors.wrong-world");
            return null;
        }

        var citizen = getCitizen(player);
        if (citizen == null)
            return null;
        var country = getCitizenCountry(citizen);
        if (country == null)
            return null;

        if (country.isBankrupt()) {
            United.messenger().send(player, "general-errors.country-bankrupt");
            return null;
        }

        if (permission != null)
            if (!hasPermission(permission, citizen))
                return null;

        return new CountryCommandHandlerContext(player, citizen, country);
    }

    protected boolean revalidate(CountryCommandHandlerContext context, String permission) {

        var country = context.country();
        if (UnitedLandsDataManager.instance().getCountry(country.getUuid()) != country
                || !country.equals(context.citizen().getCountry())) {
            United.messenger().send(context.player(), "confirmation.conditions-changed");
            return false;
        }

        if (country.isBankrupt()) {
            United.messenger().send(context.player(), "general-errors.country-bankrupt");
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

    protected Country getCitizenCountry(Citizen citizen) {
        if (citizen.getCountry() == null) {
            United.messenger().send((Player) citizen.getPlayer(), "general-errors.not-in-country");
            return null;
        }
        return citizen.getCountry();
    }

    protected boolean checkMerge(Player player, Country prevailing, Country merging) {

        var dataManager = UnitedLandsDataManager.instance();
        if (dataManager.getCountry(prevailing.getUuid()) != prevailing) {
            United.messenger().send(player, "general-errors.country-not-found", prevailing.getName());
            return false;
        }
        if (dataManager.getCountry(merging.getUuid()) != merging) {
            United.messenger().send(player, "general-errors.country-not-found", merging.getName());
            return false;
        }

        if (prevailing.equals(merging)) {
            United.messenger().send(player, "player.country.merge.cannot-merge-self");
            return false;
        }

        if (prevailing.getLeader() == null) {
            United.messenger().send(player, "player.country.merge.no-leader", prevailing.getCleanName());
            return false;
        }
        if (merging.getLeader() == null) {
            United.messenger().send(player, "player.country.merge.no-leader", merging.getCleanName());
            return false;
        }

        if (prevailing.isBankrupt()) {
            United.messenger().send(player, "player.country.merge.bankrupt", prevailing.getCleanName());
            return false;
        }
        if (merging.isBankrupt()) {
            United.messenger().send(player, "player.country.merge.bankrupt", merging.getCleanName());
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

        boolean adjacent = prevailing.getRegions().stream()
                .anyMatch(p -> merging.getRegions().stream()
                        .anyMatch(m -> PolygonUtils.sharesVertex(p.getPolygon(), m.getPolygon())));

        var claimRange = prevailing.getModifiedAttribute("CLAIM_RANGE").getCurrentValue();
        boolean inCoastalRange = !adjacent && prevailing.getRegions().stream()
                .filter(Region::isCoastal)
                .map(Region::getHomeChunkCoordinates)
                .anyMatch(p -> merging.getRegions().stream()
                        .filter(Region::isCoastal)
                        .map(Region::getHomeChunkCoordinates)
                        .anyMatch(m -> Objects.equals(p.getWorldName(), m.getWorldName())
                                && p.distance(m) <= claimRange));
        if (!adjacent && !inCoastalRange) {
            United.messenger().send(player, "player.country.merge.out-of-range",
                    prevailing.getCleanName(), merging.getCleanName(),
                    String.valueOf((int) claimRange), String.valueOf((int) (claimRange * 16)));
            return false;
        }

        return PreActionUtils.call(new CountryPreMergeEvent(prevailing, merging, player));
    }

    protected Player getOnlineLeader(Player player, Country country) {
        var leader = country.getLeader();
        var leaderPlayer = leader != null ? leader.getPlayer() : null;
        if (leaderPlayer == null || !leaderPlayer.isOnline()) {
            United.messenger().send(player, "player.country.merge.leader-offline", country.getCleanName());
            return null;
        }
        return leaderPlayer;
    }

    protected boolean hasPermission(String permission, Citizen citizen) {
        if (!PermissionManager.instance().hasRankPermission(permission, citizen)) {
            United.messenger().send((Player) citizen.getPlayer(), "general-errors.no-country-permission", permission);
            return false;
        }
        return true;
    }

}
