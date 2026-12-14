package org.unitedlands.unitedlands.commands.handlers.admin.settlement;

import java.util.List;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.unitedlands.annotations.UnitedSubCommand;
import org.unitedlands.unitedlands.classes.commandhandlers.AdminCommandHandler;
import org.unitedlands.unitedlands.classes.configs.UnitedLandsConfig;

import org.unitedlands.unitedlands.managers.UnitedLandsDataManager;
import org.unitedlands.unitedlands.utils.CoordinateUtils;
import org.unitedlands.unitedlands.utils.NameUtils;
import org.unitedlands.utils.United;

@UnitedSubCommand(
        parent = CmdAdminSettlement.class,
        name = "create",
        description = "Creates a settlement",
        usage = "/ula settlement create <settlement_name>",
        playerOnly = true
)
public class CmdAdminSettlementCreate extends AdminCommandHandler {

    @Override
    public List<String> handleTab(CommandSender sender, String[] args) {
        return null;
    }

    @Override
    public void handleCommand(CommandSender sender, String[] args) {

        var player = (Player) sender;

        if (args.length != 1) {
            sendUsage(sender);
            return;
        }

        if (!UnitedLandsConfig.get().general().worlds().contains(player.getWorld().getName())) {
            United.messenger().send(player, "general-errors.wrong-world");
            return;
        }

        if (!NameUtils.checkSettlementName(player, args[0], null))
            return;

        var chunkCoords = CoordinateUtils.locationToChunkCoordinates(player.getLocation());
        var existingChunk = UnitedLandsDataManager.instance().getSettlementChunk(chunkCoords);
        if (existingChunk != null) {
            United.messenger().send(player, "admin.settlement.create.already-claimed");
            return;
        }

        var region = UnitedLandsDataManager.instance()
                .getRegion(CoordinateUtils.locationToChunkCenterCoordinates(player.getLocation()));
        

        var settlement = UnitedLandsDataManager.instance().createSettlement(args[0], chunkCoords, player.getLocation(), region, null);
        if (settlement == null) {
            United.messenger().send(player, "general-errors.transaction-failed");
            return;
        }

        United.messenger().send(player, "admin.settlement.create.success", settlement.getCleanName());
    }

}
