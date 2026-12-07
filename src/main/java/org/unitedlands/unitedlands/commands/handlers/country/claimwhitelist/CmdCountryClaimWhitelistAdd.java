package org.unitedlands.unitedlands.commands.handlers.country.claimwhitelist;

import java.util.HashSet;
import java.util.List;

import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.unitedlands.annotations.UnitedSubCommand;
import org.unitedlands.unitedlands.classes.Settlement;
import org.unitedlands.unitedlands.classes.commandhandlers.CountryCommandHandler;
import org.unitedlands.unitedlands.managers.UnitedLandsDataManager;
import org.unitedlands.unitedlands.utils.ColorUtils;
import org.unitedlands.utils.United;

@UnitedSubCommand(
        parent = CmdCountryClaimWhitelist.class,
        name = "add",
        description = "Allows a foreign settlement to claim in the country's regions",
        usage = "/country claimwhitelist add <settlement>",
        playerOnly = true
)
public class CmdCountryClaimWhitelistAdd extends CountryCommandHandler {

    @Override
    public List<String> handleTab(CommandSender sender, String[] args) {
        if (args.length == 1) {
            var citizen = UnitedLandsDataManager.instance().getCitizen((Player) sender);
            if (citizen == null || citizen.getCountry() == null)
                return null;
            var country = citizen.getCountry();
            return UnitedLandsDataManager.instance().getSettlements().stream()
                    .filter(s -> !country.equals(s.getCountry()))
                    .filter(s -> !country.getSettlementClaimWhitelist().contains(s))
                    .map(Settlement::getName)
                    .toList();
        }
        return null;
    }

    @Override
    public void handleCommand(CommandSender sender, String[] args) {

        if (args.length != 1) {
            sendUsage(sender);
            return;
        }

        var context = validate(sender, "country.claimwhitelist");
        if (context == null)
            return;

        var country = context.country();

        var settlement = UnitedLandsDataManager.instance().getSettlement(args[0]);
        if (settlement == null) {
            United.messenger().send(context.player(), "general-errors.settlement-not-found", ColorUtils.escapeMiniMessage(args[0]));
            return;
        }

        if (country.equals(settlement.getCountry())) {
            United.messenger().send(context.player(), "player.country.claimwhitelist.add.own-settlement", settlement.getCleanName());
            return;
        }

        if (country.getSettlementClaimWhitelist().contains(settlement)) {
            United.messenger().send(context.player(), "player.country.claimwhitelist.add.already-whitelisted", settlement.getCleanName());
            return;
        }

        var whitelist = new HashSet<>(country.getSettlementClaimWhitelist());
        whitelist.add(settlement);
        country.setSettlementClaimWhitelist(whitelist);
        country.save();

        United.messenger().send(context.player(), "player.country.claimwhitelist.add.success", settlement.getCleanName(), country.getCleanName());
    }

}
