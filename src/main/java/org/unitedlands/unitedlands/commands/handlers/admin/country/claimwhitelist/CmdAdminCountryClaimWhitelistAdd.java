package org.unitedlands.unitedlands.commands.handlers.admin.country.claimwhitelist;

import java.util.HashSet;
import java.util.List;

import org.bukkit.command.CommandSender;
import org.unitedlands.annotations.UnitedSubCommand;
import org.unitedlands.unitedlands.classes.Settlement;
import org.unitedlands.unitedlands.classes.commandhandlers.AdminCommandHandler;
import org.unitedlands.unitedlands.managers.UnitedLandsDataManager;
import org.unitedlands.utils.United;

@UnitedSubCommand(
        parent = CmdAdminCountryClaimWhitelist.class,
        name = "add",
        description = "Adds a settlement to a country's claim whitelist",
        usage = "/ula country claimwhitelist add <country> <settlement_name>",
        catchAll = true
)
public class CmdAdminCountryClaimWhitelistAdd extends AdminCommandHandler {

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

        var settlement = getSettlement(sender, args[1]);
        if (settlement == null) {
            return;
        }

        if (country.equals(settlement.getCountry())) {
            United.messenger().send(sender, "admin.country.claimwhitelist.add.own-settlement", settlement.getCleanName(), country.getCleanName());
            return;
        }

        if (country.getSettlementClaimWhitelist().contains(settlement)) {
            United.messenger().send(sender, "admin.country.claimwhitelist.add.already-whitelisted", settlement.getCleanName(), country.getCleanName());
            return;
        }

        var whitelist = new HashSet<>(country.getSettlementClaimWhitelist());
        whitelist.add(settlement);
        country.setSettlementClaimWhitelist(whitelist);
        country.save();

        United.messenger().send(sender, "admin.country.claimwhitelist.add.success", settlement.getCleanName(), country.getCleanName());
    }

    @Override
    public List<String> handleTab(CommandSender sender, String[] args) {
        switch (args.length) {
            case 1:
                return UnitedLandsDataManager.instance().getCountryNames();
            case 2:
                var country = UnitedLandsDataManager.instance().getCountry(args[0]);
                if (country == null)
                    return UnitedLandsDataManager.instance().getSettlementNames();
                return UnitedLandsDataManager.instance().getSettlements().stream()
                        .filter(s -> !country.equals(s.getCountry()))
                        .filter(s -> !country.getSettlementClaimWhitelist().contains(s))
                        .map(Settlement::getName)
                        .toList();
        }
        return null;
    }

}
