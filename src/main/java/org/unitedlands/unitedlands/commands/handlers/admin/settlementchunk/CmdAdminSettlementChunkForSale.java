package org.unitedlands.unitedlands.commands.handlers.admin.settlementchunk;

import java.util.List;

import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.unitedlands.annotations.UnitedSubCommand;
import org.unitedlands.unitedlands.classes.commandhandlers.AdminCommandHandler;
import org.unitedlands.unitedlands.managers.UnitedLandsEconomyManager;
import org.unitedlands.utils.United;

@UnitedSubCommand(
        parent = CmdAdminSettlementChunk.class,
        name = "forsale",
        aliases = { "fs" },
        description = "Puts the settlement chunk you're standing in up for sale",
        usage = "/ula settlementchunk forsale <price|clear>",
        playerOnly = true
)
public class CmdAdminSettlementChunkForSale extends AdminCommandHandler {

    @Override
    public List<String> handleTab(CommandSender sender, String[] args) {
        if (args.length == 1)
            return List.of("clear");
        return null;
    }

    @Override
    public void handleCommand(CommandSender sender, String[] args) {

        if (args.length != 1) {
            sendUsage(sender);
            return;
        }

        var player = (Player) sender;
        var chunk = getSettlementChunk(player);
        if (chunk == null)
            return;

        if (args[0].equalsIgnoreCase("clear")) {
            chunk.setSalePrice(null);
            chunk.save();
            United.messenger().send(player, "player.settlementchunk.forsale.cleared");
            return;
        }

        if (chunk.hasOwner()) {
            United.messenger().send(player, "admin.settlementchunk.forsale.has-owner", chunk.getOwner().getName());
            return;
        }

        int price;
        try {
            price = Integer.parseInt(args[0]);
        } catch (NumberFormatException ex) {
            United.messenger().send(player, "general-errors.wrong-number-format", args[0]);
            return;
        }
        if (price < 0) {
            United.messenger().send(player, "general-errors.amount-negative");
            return;
        }

        chunk.setSalePrice(price);
        chunk.save();

        United.messenger().send(player, "admin.settlementchunk.forsale.success",
                chunk.getCoordinates().toCleanString(), chunk.getSettlement().getCleanName(),
                UnitedLandsEconomyManager.instance().format(price));
    }

}
