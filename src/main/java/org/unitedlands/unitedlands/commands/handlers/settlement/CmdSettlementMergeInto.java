package org.unitedlands.unitedlands.commands.handlers.settlement;

import java.util.List;

import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.unitedlands.annotations.UnitedSubCommand;
import org.unitedlands.unitedlands.classes.Confirmation;
import org.unitedlands.unitedlands.classes.Settlement;
import org.unitedlands.unitedlands.classes.commandhandlers.SettlementCommandHandler;
import org.unitedlands.unitedlands.managers.UnitedLandsDataManager;
import org.unitedlands.unitedlands.utils.PolygonUtils;
import org.unitedlands.utils.United;


@UnitedSubCommand(
    parent          = CmdSettlement.class,
    name            = "mergeinto",
    description     = "Merges a settlement into the target settlement",
    usage           = "/settlement mergeinto <target_settlememt>",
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

        if (args.length == 0) {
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

        if (!checkMergeInto(context, targetSettlement))
            return;

        if (getOnlineTargetMayor(context, targetSettlement) == null)
            return;

        var confirmStr = United.messenger().get("player.merge.confirm", targetSettlement.getCleanName());

        var mergeConfirm = new Confirmation("merge");
        mergeConfirm.setValidator(() -> revalidate(context, "settlement.merge") && checkMergeInto(context, targetSettlement));
        mergeConfirm.setRunnable(() -> {

            var targetMayorPlayer = getOnlineTargetMayor(context, targetSettlement);
            if (targetMayorPlayer == null)
                return;

            var requestStr = United.messenger().get("player.merge.request", context.settlement().getCleanName());
            var targetMergeConfirm = new Confirmation("merge-request");
            targetMergeConfirm.setValidator(() -> {
                if (revalidate(context, "settlement.merge")
                        && checkMergeInto(context, targetSettlement)
                        && targetSettlement.getMayor() != null
                        && targetSettlement.getMayor().getUuid().equals(targetMayorPlayer.getUniqueId()))
                    return true;
                United.messenger().send(targetMayorPlayer, "confirmation.conditions-changed");
                return false;
            });
            targetMergeConfirm.setRunnable(() -> {

                UnitedLandsDataManager.instance().mergeSettlements(targetSettlement, context.settlement());

                United.messenger().send(Bukkit.getServer(), "player.settlement.merge.broadcast",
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

    private boolean checkMergeInto(SettlementCommandHandlerContext context, Settlement targetSettlement) {

        var player = context.player();
        var settlement = context.settlement();

        if (UnitedLandsDataManager.instance().getSettlement(targetSettlement.getUuid()) != targetSettlement) {
            United.messenger().send(player, "general-errors.settlement-not-found", targetSettlement.getName());
            return false;
        }

        if (targetSettlement.equals(settlement)) {
            United.messenger().send(player, "player.merge.cannot-merge-self");
            return false;
        }

        if (settlement.isCapital()) {
            United.messenger().send(player, "player.settlement.merge.is-capital", settlement.getCleanName());
            return false;
        }

        if (targetSettlement.getMayor() == null) {
            United.messenger().send(player, "player.merge.target-is-npc");
            return false;
        }

        if (settlement.hasRegion()) {
            if (targetSettlement.hasRegion()) {
                // Check same region and region adjecency
                if (!targetSettlement.getRegion().equals(settlement.getRegion())) {
                    if (!PolygonUtils.sharesVertex(targetSettlement.getRegion().getPolygon(), settlement.getRegion().getPolygon())) {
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
            if (targetSettlement.hasRegion()) {
                United.messenger().send(player, "player.merge.target-in-region");
                return false;
            }
        }

        if (settlement.hasCountry() && targetSettlement.hasCountry()) {
            // Country settlements can only merge with settlements in their own country
            if (!targetSettlement.getCountry().equals(settlement.getCountry())) {
                United.messenger().send(player, "player.merge.cannot-merge-foreign-settlement", targetSettlement.getName());
                return false;
            }
        }

        return true;
    }

}
