package org.unitedlands.unitedlands.commands.handlers.settlement;

import java.util.List;
import org.bukkit.command.CommandSender;
import org.unitedlands.annotations.UnitedSubCommand;
import org.unitedlands.unitedlands.classes.Confirmation;
import org.unitedlands.unitedlands.classes.commandhandlers.SettlementCommandHandler;
import org.unitedlands.unitedlands.managers.UnitedLandsDataManager;
import org.unitedlands.utils.United;
import org.unitedlands.unitedlands.classes.events.settlement.SettlementCitizenRemovalCause;

@UnitedSubCommand(
        parent = CmdSettlement.class,
        name = "leave",
        description = "Makes the player leave the settlement",
        usage = "/settlement leave",
        playerOnly = true
)
public class CmdSettlementLeave extends SettlementCommandHandler {

    @Override
    public List<String> handleTab(CommandSender sender, String[] args) {
        return null;
    }

    @Override
    public void handleCommand(CommandSender sender, String[] args) {

        var context = validate(sender, null, true);
        if (context == null)
            return;

        if (!checkLeave(context))
            return;

        Confirmation leave = new Confirmation("settlement-leave");
        leave.setValidator(() -> revalidate(context, null, true) && checkLeave(context));
        leave.setRunnable(() -> {

            if (!UnitedLandsDataManager.instance().removeCitizenFromSettlement(context.settlement(), context.citizen(),
                    SettlementCitizenRemovalCause.LEAVE, context.player()))
                return;

            United.messenger().send(context.settlement().getOnlinePlayers(), "player.settlement.player-left", context.player().getName());
            United.messenger().send(context.player(), "player.settlement.leave.settlement-left", context.settlement().getCleanName());

        })
                .setTitle(United.messenger().get("player.settlement.leave.confirm", context.settlement().getCleanName()))
                .setSender(context.player())
                .setReceiver(context.player())
                .send();
    }

    private boolean checkLeave(SettlementCommandHandlerContext context) {

        if (context.citizen().hasSettlementRank("mayor")) {
            United.messenger().send(context.player(), "player.settlement.leave.is-mayor");
            return false;
        }

        if (context.citizen().hasCountryRank("leader")) {
            United.messenger().send(context.player(), "player.settlement.leave.is-leader");
            return false;
        }

        return true;
    }

}
