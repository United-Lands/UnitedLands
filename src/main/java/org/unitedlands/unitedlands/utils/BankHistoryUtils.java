package org.unitedlands.unitedlands.utils;

import java.text.SimpleDateFormat;
import java.util.UUID;

import org.bukkit.entity.Player;
import org.unitedlands.unitedlands.UnitedLands;
import org.unitedlands.unitedlands.managers.UnitedLandsEconomyManager;
import org.unitedlands.utils.United;

public class BankHistoryUtils {

    private static final int PAGE_SIZE = 5;

    public static void sendBankHistory(Player player, UUID accountId, String title, String[] args) {

        var page = 0;
        if (args.length == 1) {
            try {
                page = (Integer.parseInt(args[0]) - 1);
            } catch (Exception ex) {
                United.messenger().send(player, "general-errors.wrong-number-format", ColorUtils.escapeMiniMessage(args[0]));
                return;
            }
            if (page < 0) {
                United.messenger().send(player, "general-errors.invalid-page");
                return;
            }
        }

        UnitedLandsEconomyManager.instance().getBankRecordsAsync(accountId, page, PAGE_SIZE)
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
