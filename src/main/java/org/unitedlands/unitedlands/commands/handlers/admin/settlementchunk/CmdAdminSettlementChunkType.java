package org.unitedlands.unitedlands.commands.handlers.admin.settlementchunk;

import java.util.List;

import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.unitedlands.annotations.UnitedSubCommand;
import org.unitedlands.unitedlands.classes.commandhandlers.AdminCommandHandler;
import org.unitedlands.unitedlands.classes.configs.UnitedLandsConfig;
import org.unitedlands.utils.United;

@UnitedSubCommand(
        parent = CmdAdminSettlementChunk.class,
        name = "type",
        description = "Sets the type of the settlement chunk you're standing in",
        usage = "/ula settlementchunk type <type>",
        playerOnly = true
)
public class CmdAdminSettlementChunkType extends AdminCommandHandler {

    @Override
    public List<String> handleTab(CommandSender sender, String[] args) {
        if (args.length == 1)
            return UnitedLandsConfig.get().settlementChunks().toMap().keySet().stream().toList();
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

        var type = args[0];
        if (!UnitedLandsConfig.get().settlementChunks().has(type)) {
            United.messenger().send(player, "player.settlementchunk.settype.unknown-type", type);
            return;
        }

        if (type.equals(chunk.getChunkType())) {
            United.messenger().send(player, "player.settlementchunk.settype.already-type", type);
            return;
        }

        chunk.resetOverrides();
        chunk.setChunkType(type);
        chunk.save();

        United.messenger().send(player, "admin.settlementchunk.settype.success",
                chunk.getCoordinates().toCleanString(), chunk.getSettlement().getCleanName(), type);
    }

}
