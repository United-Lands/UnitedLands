package org.unitedlands.unitedlands.commands.handlers.admin.country.claimwhitelist;

import java.util.List;

import org.bukkit.command.CommandSender;
import org.unitedlands.annotations.UnitedSubCommand;
import org.unitedlands.unitedlands.classes.Settlement;
import org.unitedlands.unitedlands.classes.commandhandlers.AdminCommandHandler;
import org.unitedlands.unitedlands.managers.UnitedLandsDataManager;
import org.unitedlands.utils.United;

@UnitedSubCommand(
        parent = CmdAdminCountryClaimWhitelist.class,
        name = "list",
        description = "Shows a country's claim whitelist",
        usage = "/ula country claimwhitelist list <country>"
)
public class CmdAdminCountryClaimWhitelistList extends AdminCommandHandler {

    @Override
    public List<String> handleTab(CommandSender sender, String[] args) {
        if (args.length == 1) {
            return UnitedLandsDataManager.instance().getCountryNames();
        }
        return null;
    }

    @Override
    public void handleCommand(CommandSender sender, String[] args) {

        if (args.length != 1) {
            sendUsage(sender);
            return;
        }

        var country = getCountry(sender, args[0]);
        if (country == null) {
            return;
        }

        var whitelist = country.getSettlementClaimWhitelist();

        if (whitelist.isEmpty()) {
            United.messenger().send(sender, "player.country.claimwhitelist.list.empty", country.getCleanName());
            return;
        }

        var whitelistStr = String.join(", ", whitelist.stream().map(Settlement::getName).sorted(String.CASE_INSENSITIVE_ORDER).toList());

        United.messenger().send(sender, "player.country.claimwhitelist.list.success", country.getCleanName(), whitelistStr);
    }

}
