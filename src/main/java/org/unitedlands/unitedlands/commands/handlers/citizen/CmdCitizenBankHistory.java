package org.unitedlands.unitedlands.commands.handlers.citizen;

import java.text.SimpleDateFormat;

import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.unitedlands.annotations.UnitedSubCommand;
import org.unitedlands.unitedlands.UnitedLands;
import org.unitedlands.unitedlands.classes.commandhandlers.SettlementCommandHandler;

import org.unitedlands.unitedlands.managers.UnitedLandsEconomyManager;
import org.unitedlands.unitedlands.utils.ColorUtils;
import org.unitedlands.utils.United;

@UnitedSubCommand(
        parent = CmdCitizen.class,
        name = "bankhistory",
        description = "Shows the citizen's bank history",
        usage = "/citizen bankhistory [page]",
        playerOnly = true
)
public class CmdCitizenBankHistory extends SettlementCommandHandler {

    private final int PAGE_SIZE = 5;

    @Override
    public void handleCommand(CommandSender sender, String[] args) {

        var player = (Player) sender;

        var startIndex = 0;
        if (args.length == 1) {
            try {
                startIndex = (Integer.parseInt(args[0]) - 1);
            } catch (Exception ex) {
                United.messenger().send(player, "general-errors.wrong-number-format", ColorUtils.escapeMiniMessage(args[0]));
                return;
            }
            if (startIndex < 0) {
                United.messenger().send(player, "general-errors.invalid-page");
                return;
            }
        }

        UnitedLandsEconomyManager.instance().getBankRecordsAsync(player.getUniqueId(), startIndex, PAGE_SIZE)
                .thenAcceptAsync(records -> {
                    if (!player.isOnline())
                        return;

                    United.messenger().sendRaw(player, "<bold>" + player.getName() + " Bank History:</bold>");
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
