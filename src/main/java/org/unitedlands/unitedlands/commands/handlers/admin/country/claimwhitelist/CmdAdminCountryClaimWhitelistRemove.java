package org.unitedlands.unitedlands.commands.handlers.admin.country.claimwhitelist;

import java.util.HashSet;
import java.util.List;

import org.bukkit.command.CommandSender;
import org.unitedlands.annotations.UnitedSubCommand;
import org.unitedlands.unitedlands.classes.Settlement;
import org.unitedlands.unitedlands.classes.commandhandlers.AdminCommandHandler;
import org.unitedlands.unitedlands.managers.UnitedLandsDataManager;
import org.unitedlands.unitedlands.utils.ColorUtils;
import org.unitedlands.utils.United;

@UnitedSubCommand(
        parent = CmdAdminCountryClaimWhitelist.class,
        name = "remove",
        description = "Removes a settlement from a country's claim whitelist",
        usage = "/ula country claimwhitelist remove <country> <settlement_name>",
        catchAll = true
)
public class CmdAdminCountryClaimWhitelistRemove extends AdminCommandHandler {

    @Override
    public void handleCommand(CommandSender sender, String[] args) {

        if (args.length != 2) {
            sendUsage(sender);
            return;
        }

        var country = getCountry(sender, args[0]);
        if (country == null) {
            return;
        }

        var settlement = country.getSettlementClaimWhitelist().stream()
                .filter(s -> args[1].equalsIgnoreCase(s.getName()))
                .findFirst()
                .orElse(null);

        if (settlement == null) {
            United.messenger().send(sender, "admin.country.claimwhitelist.remove.not-whitelisted", ColorUtils.escapeMiniMessage(args[1]), country.getCleanName());
            return;
        }

        var whitelist = new HashSet<>(country.getSettlementClaimWhitelist());
        whitelist.remove(settlement);
        country.setSettlementClaimWhitelist(whitelist);
        country.save();

        United.messenger().send(sender, "admin.country.claimwhitelist.remove.success", settlement.getCleanName(), country.getCleanName());
    }

    @Override
    public List<String> handleTab(CommandSender sender, String[] args) {
        switch (args.length) {
            case 1:
                return UnitedLandsDataManager.instance().getCountryNames();
            case 2:
                var country = UnitedLandsDataManager.instance().getCountry(args[0]);
                if (country != null)
                    return country.getSettlementClaimWhitelist().stream().map(Settlement::getName).toList();
        }
        return null;
    }

}
