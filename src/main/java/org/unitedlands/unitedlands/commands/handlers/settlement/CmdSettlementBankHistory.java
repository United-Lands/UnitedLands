package org.unitedlands.unitedlands.commands.handlers.settlement;

import java.text.SimpleDateFormat;

import org.bukkit.command.CommandSender;
import org.unitedlands.annotations.UnitedSubCommand;
import org.unitedlands.unitedlands.UnitedLands;
import org.unitedlands.unitedlands.classes.commandhandlers.SettlementCommandHandler;

import org.unitedlands.unitedlands.managers.UnitedLandsEconomyManager;
import org.unitedlands.unitedlands.utils.ColorUtils;
import org.unitedlands.utils.United;

@UnitedSubCommand(
        parent = CmdSettlement.class,
        name = "bankhistory",
        description = "Shows the settlement's bank history",
        usage = "/settlement bankhistory [page]",
        playerOnly = true
)
public class CmdSettlementBankHistory extends SettlementCommandHandler {

    private final int PAGE_SIZE = 5;

    @Override
    public void handleCommand(CommandSender sender, String[] args) {

        var context = validate(sender, "settlement.bankhistory");
        if (context == null)
            return;

        var startIndex = 0;
        if (args.length == 1) {
            try {
                startIndex = (Integer.parseInt(args[0]) - 1);
            } catch (Exception ex) {
                United.messenger().send(context.player(), "general-errors.wrong-number-format", ColorUtils.escapeMiniMessage(args[0]));
                return;
            }
            if (startIndex < 0) {
                United.messenger().send(context.player(), "general-errors.invalid-page");
                return;
            }
        }

        var player = context.player();
        var title = context.settlement().getCleanName();
        UnitedLandsEconomyManager.instance().getBankRecordsAsync(context.settlement().getUuid(), startIndex, PAGE_SIZE)
                .thenAcceptAsync(records -> {
                    if (!player.isOnline())
                        return;

                    United.messenger().sendRaw(player, "<bold>" + title + " Bank History:</bold>");
                    for (var record : records) {

                        var timeStamp = "<gray>[" + new SimpleDateFormat("dd-MM-yyyy HH:mm").format(record.getTimestamp()) + "]</gray>";
                        var amount = record.getAmount() > 0 ?
                                     "<green>+"  + UnitedLandsEconomyManager.instance().format(record.getAmount()) + "<green>" :
                                     "<red>"  + UnitedLandsEconomyManager.instance().format(record.getAmount()) + "<red>";

                        United.messenger().sendRaw(player,
                            timeStamp + " " + amount + " <gray>(" + record.getDetails() + ")</gray>");
                    }
                }, UnitedLands.mainThreadExecutor());
    }

}
