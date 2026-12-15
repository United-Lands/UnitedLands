package org.unitedlands.unitedlands.commands.handlers.country.titles;

import java.util.List;

import org.bukkit.command.CommandSender;
import org.unitedlands.annotations.UnitedSubCommand;
import org.unitedlands.unitedlands.classes.commandhandlers.CountryCommandHandler;
import org.unitedlands.unitedlands.classes.configs.UnitedLandsTitlesConfig;
import org.unitedlands.unitedlands.managers.PermissionManager;
import org.unitedlands.unitedlands.managers.TitleManager;
import org.unitedlands.utils.United;

@UnitedSubCommand(
        parent = CmdCountryTitle.class,
        name = "claim",
        description = "Claims a country title",
        usage = "/country title claim <title>",
        playerOnly = true
)
public class CmdCountryTitleClaim extends CountryCommandHandler {

    @Override
    public List<String> handleTab(CommandSender sender, String[] args) {
        if (args.length == 1) {
            var holders = TitleManager.instance().getUniqueTitleHolders();
            return TitleManager.instance().getTitleArguments(UnitedLandsTitlesConfig.get().uniqueTitles().keys().stream()
                    .filter(t -> !holders.containsKey(t))
                    .toList());
        }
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

        var context = validate(sender, "country.title.claim");
        if (context == null)
            return;

        if (TitleManager.instance().isUniqueTitleClaimed(title)) {
            var holder = TitleManager.instance().getUniqueTitleHolder(title);
            United.messenger().send(sender, "player.country.titles.already-claimed", holder.getCleanName());
            return;
        }

        if (TitleManager.instance().hasReachedTierClaimLimit(context.country(), title)) {
            United.messenger().send(sender, "player.country.titles.tier-claim-limit",
                    String.valueOf(TitleManager.instance().getMaxTitleClaimsPerTier(context.country())),
                    String.valueOf(TitleManager.instance().getTitleTier(title)));
            return;
        }

        var validation = TitleManager.instance().validateUniqueTitle(context.country(), title);

        if (!validation.missingPrimaryRegions().isEmpty()) {
            United.messenger().send(sender, "player.country.titles.missing-regions", String.join(", ", validation.missingPrimaryRegions()));
            return;
        }

        if (validation.ownedSecondaryRegions().size() < validation.requiredSecondaryRegionCount()) {
            var secondaryRegions = UnitedLandsTitlesConfig.get().uniqueTitles().get(title).secondaryRegions();
            if (secondaryRegions == null || secondaryRegions.isEmpty()) {
                United.messenger().send(sender, "player.country.titles.missing-any-regions",
                        String.valueOf(validation.ownedSecondaryRegions().size()),
                        String.valueOf(validation.requiredSecondaryRegionCount()));
                return;
            }
            United.messenger().send(sender, "player.country.titles.missing-secondary-regions",
                    String.valueOf(validation.ownedSecondaryRegions().size()),
                    String.valueOf(validation.requiredSecondaryRegionCount()),
                    String.join(", ", validation.missingSecondaryRegions()));
            return;
        }

        context.country().addClaimedTitle(title);
        context.country().save();

        United.messenger().broadcast("player.country.titles.success-broadcast", context.country().getCleanName(), TitleManager.instance().getTitleName(title));

        if (PermissionManager.instance().hasRankPermission("country.title.equip", context.citizen())
                && TitleManager.instance().getRemainingEquipCooldown(context.country()) <= 0L)
            United.messenger().send(sender, "player.country.titles.equip-offer", false,
                    TitleManager.instance().getTitleName(title), title);
    }

}
