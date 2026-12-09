package org.unitedlands.unitedlands.commands.handlers.settlement;

import java.util.List;

import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.unitedlands.annotations.UnitedSubCommand;
import org.unitedlands.unitedlands.classes.Confirmation;
import org.unitedlands.unitedlands.classes.Settlement;
import org.unitedlands.unitedlands.classes.commandhandlers.SettlementCommandHandler;
import org.unitedlands.unitedlands.managers.UnitedLandsDataManager;
import org.unitedlands.utils.United;


@UnitedSubCommand(
    parent          = CmdSettlement.class,
    name            = "mergeinto",
    description     = "Merges a settlement into the target settlement",
    usage           = "/settlement mergeinto <target_settlement>",
    playerOnly      = true
)
public class CmdSettlementMergeInto extends SettlementCommandHandler {

    @Override
    public List<String> handleTab(CommandSender sender, String[] args) {
        if (args.length == 1)
            return UnitedLandsDataManager.instance().getSettlementNames();
        return null;
    }

    @Override
    public void handleCommand(CommandSender sender, String[] args) {

        if (args.length != 1) {
            sendUsage(sender);
            return;
        }

        var context = validate(sender, "settlement.merge");
        if (context == null)
            return;

        var targetSettlement = UnitedLandsDataManager.instance().getSettlement(args[0]);
        if (targetSettlement == null) {
            United.messenger().send(sender, "general-errors.settlement-not-found", args[0]);
            return;
        }

        if (!checkMerge(context.player(), targetSettlement, context.settlement()))
            return;

        if (getOnlineTargetMayor(context, targetSettlement) == null)
            return;

        var confirmStr = United.messenger().get("player.merge.confirm", targetSettlement.getCleanName());

        var mergeConfirm = new Confirmation("merge");
        mergeConfirm.setValidator(() -> revalidate(context, "settlement.merge") && checkMerge(context.player(), targetSettlement, context.settlement()));
        mergeConfirm.setRunnable(() -> {

            var targetMayorPlayer = getOnlineTargetMayor(context, targetSettlement);
            if (targetMayorPlayer == null)
                return;

            var requestStr = United.messenger().get("player.merge.request", context.settlement().getCleanName());
            var targetMergeConfirm = new Confirmation("merge-request");
            targetMergeConfirm.setValidator(() -> {
                if (revalidate(context, "settlement.merge")
                        && checkMerge(context.player(), targetSettlement, context.settlement())
                        && targetSettlement.getMayor() != null
                        && targetSettlement.getMayor().getUuid().equals(targetMayorPlayer.getUniqueId()))
                    return true;
                United.messenger().send(targetMayorPlayer, "confirmation.conditions-changed");
                return false;
            });
            targetMergeConfirm.setRunnable(() -> {

                if (!UnitedLandsDataManager.instance().mergeSettlements(targetSettlement, context.settlement(), context.player()))
                    return;

                United.messenger().broadcast("player.settlement.merge.broadcast",
                    targetSettlement.getCleanName(),
                    context.settlement().getCleanName());

            })
            .setTitle(requestStr)
            .setSender(context.player())
            .setReceiver(targetMayorPlayer)
            .send();

        })
        .setTitle(confirmStr)
        .setSender(context.player())
        .setReceiver(context.player())
        .send();

    }

    private Player getOnlineTargetMayor(SettlementCommandHandlerContext context, Settlement targetSettlement) {
        var targetMayor = targetSettlement.getMayor();
        var targetMayorPlayer = targetMayor != null ? targetMayor.getPlayer() : null;
        if (targetMayorPlayer == null || !targetMayorPlayer.isOnline()) {
            United.messenger().send(context.player(), "player.merge.target-mayor-offline");
            return null;
        }
        return targetMayorPlayer;
    }

}
