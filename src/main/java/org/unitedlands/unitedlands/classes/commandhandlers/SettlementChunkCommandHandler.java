package org.unitedlands.unitedlands.classes.commandhandlers;

import java.util.List;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.unitedlands.registrars.command.UnitedCommandExecutor;
import org.unitedlands.unitedlands.classes.Citizen;
import org.unitedlands.unitedlands.classes.LocationMembership;
import org.unitedlands.unitedlands.classes.SettlementChunk;
import org.unitedlands.unitedlands.classes.configs.UnitedLandsConfig;
import org.unitedlands.unitedlands.managers.UnitedLandsDataManager;
import org.unitedlands.unitedlands.managers.PermissionManager;
import org.unitedlands.unitedlands.managers.PlayerCacheManager;
import org.unitedlands.unitedlands.utils.CoordinateUtils;
import org.unitedlands.utils.United;

public class SettlementChunkCommandHandler implements UnitedCommandExecutor {

    public record SettlementChunkCommandHandlerContext(Player player, Citizen citizen,
            SettlementChunk settlementChunk) {
    }

    @Override
    public void handleCommand(CommandSender arg0, String[] arg1) {

    }

    @Override
    public List<String> handleTab(CommandSender arg0, String[] arg1) {
        return null;
    }

    protected SettlementChunkCommandHandlerContext validate(CommandSender sender, String permission) {

        var player = (Player) sender;

        if (!UnitedLandsConfig.get().general().worlds().contains(player.getLocation().getWorld().getName())) {
            United.messenger().send(player, "general-errors.wrong-world");
            return null;
        }

        var citizen = getCitizen(player);
        if (citizen == null)
            return null;
        var settlementChunk = getSettlementChunk(player);
        if (settlementChunk == null)
            return null;

        if (permission != null)
            if (!hasPermission(permission, citizen, settlementChunk))
                return null;

        return new SettlementChunkCommandHandlerContext(player, citizen, settlementChunk);
    }

    protected Citizen getCitizen(Player player) {
        var citizen = UnitedLandsDataManager.instance().getCitizen(player);
        if (citizen == null) {
            United.messenger().send(player, "general-errors.no-citizen-data", player.getName());
            return null;
        }
        return citizen;
    }

    protected SettlementChunk getSettlementChunk(Player player) {
        var chunkCoordinates = CoordinateUtils.locationToChunkCoordinates(player.getLocation());
        var settlementChunk = UnitedLandsDataManager.instance().getSettlementChunk(chunkCoordinates);
        if (settlementChunk == null) {
            United.messenger().send(player, "general-errors.not-in-claim");
            return null;
        }
        return settlementChunk;
    }

    protected boolean hasPermission(String permission, Citizen citizen, SettlementChunk settlementChunk) {
        if (!settlementChunk.getSettlement().equals(citizen.getSettlement())) {
            United.messenger().send((Player) citizen.getPlayer(), "general-errors.no-claim-permission");
            return false;
        }
        if (settlementChunk.getSettlement().isBankrupt()) {
            United.messenger().send((Player) citizen.getPlayer(), "general-errors.settlement-bankrupt");
            return false;
        }
        if (!PermissionManager.instance().hasRankPermission(permission, citizen)) {
            United.messenger().send((Player) citizen.getPlayer(), "general-errors.no-settlement-permission", permission);
            return false;
        }
        return true;
    }

    protected boolean hasChunkPermission(SettlementChunk chunk, Player player) {
        var playerCache = PlayerCacheManager.instance().getPlayerCache(player);
        var membership = chunk.equals(playerCache.getCachedSettlementChunk())
                ? playerCache.getChunkMembership()
                : PermissionManager.instance().calculateChunkMembership(chunk, player);
        if ((membership & (LocationMembership.OWNER | LocationMembership.TRUSTED)) != 0) {
            return true;
        } else {
            United.messenger().send(player, "general-errors.no-claim-permission");
            return false;
        }
    }

    protected boolean isOwner(SettlementChunk settlementChunk, Citizen citizen) {
        return settlementChunk.hasOwner() && settlementChunk.getOwner().equals(citizen);
    }

}
