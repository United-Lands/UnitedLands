package org.unitedlands.unitedlands.commands.handlers.settlement;

import java.util.List;

import org.bukkit.command.CommandSender;
import org.unitedlands.annotations.UnitedSubCommand;
import org.unitedlands.unitedlands.classes.Confirmation;
import org.unitedlands.unitedlands.classes.commandhandlers.SettlementCommandHandler;

import org.unitedlands.unitedlands.managers.UnitedLandsDataManager;
import org.unitedlands.utils.United;
import org.unitedlands.unitedlands.classes.events.settlement.SettlementRemovalCause;

@UnitedSubCommand(
    parent          = CmdSettlement.class,
    name            = "delete",
    description     = "Deletes a settlement",
    usage           = "/settlement delete",
    playerOnly      = true
)
public class CmdSettlementDelete extends SettlementCommandHandler {

    @Override
    public List<String> handleTab(CommandSender sender, String[] args) {
        return null;
    }

    @Override
    public void handleCommand(CommandSender sender, String[] args) {

        var context = validate(sender, "settlement.delete");
        if (context == null)
            return;

        if (!checkDelete(context))
            return;

        Confirmation delete = new Confirmation("settlement-delete");
        delete.setValidator(() -> revalidate(context, "settlement.delete") && checkDelete(context));
        delete.setRunnable(() -> {
            if (!UnitedLandsDataManager.instance().removeSettlement(context.settlement(), SettlementRemovalCause.PLAYER, context.player()))
                return;
            United.messenger().broadcast("player.settlement.delete.broadcast-message", context.settlement().getCleanName());
        })
                .setTitle(United.messenger().get("player.settlement.delete.confirm", context.settlement().getCleanName()))
                .setSender(context.player())
                .setReceiver(context.player())
                .send();
    }

    private boolean checkDelete(SettlementCommandHandlerContext context) {
        if (context.settlement().isCapital()) {
            United.messenger().send(context.player(), "player.settlement.delete.is-capital");
            return false;
        }
        return true;
    }

}
