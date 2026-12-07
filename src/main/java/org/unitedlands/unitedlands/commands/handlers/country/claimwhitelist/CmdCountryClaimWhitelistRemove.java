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
        name = "remove",
        description = "Removes a settlement from the country's claim whitelist",
        usage = "/country claimwhitelist remove <settlement>",
        playerOnly = true
)
public class CmdCountryClaimWhitelistRemove extends CountryCommandHandler {

    @Override
    public List<String> handleTab(CommandSender sender, String[] args) {
        if (args.length == 1) {
            var citizen = UnitedLandsDataManager.instance().getCitizen((Player) sender);
            if (citizen == null || citizen.getCountry() == null)
                return null;
            return citizen.getCountry().getSettlementClaimWhitelist().stream()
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

        var settlement = country.getSettlementClaimWhitelist().stream()
                .filter(s -> args[0].equalsIgnoreCase(s.getName()))
                .findFirst()
                .orElse(null);

        if (settlement == null) {
            United.messenger().send(context.player(), "player.country.claimwhitelist.remove.not-whitelisted", ColorUtils.escapeMiniMessage(args[0]));
            return;
        }

        var whitelist = new HashSet<>(country.getSettlementClaimWhitelist());
        whitelist.remove(settlement);
        country.setSettlementClaimWhitelist(whitelist);
        country.save();

        United.messenger().send(context.player(), "player.country.claimwhitelist.remove.success", settlement.getCleanName(), country.getCleanName());
    }

}
