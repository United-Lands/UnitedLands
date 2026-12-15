package org.unitedlands.unitedlands.commands.handlers.country.titles;

import java.util.ArrayList;
import java.util.List;

import org.bukkit.command.CommandSender;
import org.unitedlands.annotations.UnitedSubCommand;
import org.unitedlands.unitedlands.UnitedLands;
import org.unitedlands.unitedlands.classes.commandhandlers.CountryCommandHandler;
import org.unitedlands.unitedlands.classes.configs.UnitedLandsTitlesConfig;
import org.unitedlands.unitedlands.managers.TitleManager;
import org.unitedlands.utils.United;

@UnitedSubCommand(
        parent = CmdCountryTitle.class,
        name = "check",
        description = "Checks the requirements of a country title",
        usage = "/country title check <title>",
        playerOnly = true
)
public class CmdCountryTitleCheck extends CountryCommandHandler {

    @Override
    public List<String> handleTab(CommandSender sender, String[] args) {
        if (args.length == 1)
            return TitleManager.instance().getTitleArguments(UnitedLandsTitlesConfig.get().uniqueTitles().keys());
        return null;
    }

    @Override
    public void handleCommand(CommandSender sender, String[] args) {

        if (args.length != 1) {
            sendUsage(sender);
            return;
        }

        var title = TitleManager.instance().resolveUniqueTitle(args[0]);
        if (title == null) {
            United.messenger().send(sender, "player.country.titles.unknown-title", args[0]);
            return;
        }

        var context = validate(sender, null);
        if (context == null)
            return;

        var country = context.country();
        var titleValidation = TitleManager.instance().validateUniqueTitle(country, title);

        United.messenger().send(sender, "player.country.titles.check.header", false,
                TitleManager.instance().getTitleName(title));
        United.messenger().send(sender, "player.country.titles.info-tier", false,
                String.valueOf(TitleManager.instance().getTitleTier(title)));
        United.messenger().send(sender, "player.country.titles.check.primary-regions", false,
                formatRegions(sender, titleValidation.ownedPrimaryRegions(), titleValidation.missingPrimaryRegions()),
                String.valueOf(titleValidation.ownedPrimaryRegions().size()),
                String.valueOf(titleValidation.requiredPrimaryRegionCount()));
        United.messenger().send(sender, "player.country.titles.check.secondary-regions", false,
                formatRegions(sender, titleValidation.ownedSecondaryRegions(), titleValidation.missingSecondaryRegions()),
                String.valueOf(titleValidation.ownedSecondaryRegions().size()),
                String.valueOf(titleValidation.requiredSecondaryRegionCount()));

        var holder = TitleManager.instance().getUniqueTitleHolder(title);
        if (holder != null && holder.equals(country))
            United.messenger().send(sender, "player.country.titles.check.held", false);
        else if (holder != null)
            United.messenger().send(sender, "player.country.titles.check.held-by-other", false, holder.getCleanName());
        else if (TitleManager.instance().hasReachedTierClaimLimit(country, title))
            United.messenger().send(sender, "player.country.titles.check.tier-limit", false,
                    String.valueOf(TitleManager.instance().getMaxTitleClaimsPerTier(country)),
                    String.valueOf(TitleManager.instance().getTitleTier(title)));
        else if (titleValidation.claimable())
            United.messenger().send(sender, "player.country.titles.check.claimable", false);
        else
            United.messenger().send(sender, "player.country.titles.check.not-claimable", false);

        var remainingGraceTime = TitleManager.instance().getRemainingGraceTime(country, title);
        if (remainingGraceTime != null && country.hasClaimedTitle(title))
            United.messenger().send(sender, "player.country.titles.grace-remaining",
                    United.formatter().formatDuration(remainingGraceTime));
    }

    private String formatRegions(CommandSender sender, List<String> owned, List<String> missing) {
        List<String> regions = new ArrayList<>();
        for (var region : owned)
            regions.add(United.messenger().get(sender, "player.country.titles.check.region-owned", UnitedLands.instance(), region));
        for (var region : missing)
            regions.add(United.messenger().get(sender, "player.country.titles.check.region-missing", UnitedLands.instance(), region));
        return String.join(United.messenger().get(sender, "player.country.titles.check.region-separator", UnitedLands.instance()), regions);
    }

}
