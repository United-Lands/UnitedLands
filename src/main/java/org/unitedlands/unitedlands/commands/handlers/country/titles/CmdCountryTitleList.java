package org.unitedlands.unitedlands.commands.handlers.country.titles;

import java.util.Collection;
import java.util.List;

import org.unitedlands.annotations.UnitedSubCommand;
import org.unitedlands.unitedlands.classes.commandhandlers.PaginatedListCommandHandler;
import org.unitedlands.unitedlands.classes.configs.UnitedLandsTitlesConfig;
import org.unitedlands.unitedlands.classes.lists.ListCriterion;
import org.unitedlands.unitedlands.managers.TitleManager;
import org.unitedlands.utils.United;

@UnitedSubCommand(
        parent = CmdCountryTitle.class,
        name = "list",
        description = "Lists all unique country titles",
        usage = "/country title list [criterion] [asc|desc] [page]"
)
public class CmdCountryTitleList extends PaginatedListCommandHandler<String> {

    private static final List<ListCriterion<String>> CRITERIA = List.of(
            new ListCriterion<>("name", t -> TitleManager.instance().getTitleName(t).toLowerCase(),
                    (t, v) -> describeHolder(t), false),
            new ListCriterion<>("holder", CmdCountryTitleList::getHolderName,
                    (t, v) -> describeHolder(t), false),
            new ListCriterion<>("tier", t -> TitleManager.instance().getTitleTier(t),
                    (t, v) -> United.messenger().get("player.lists.values.tier", v, describeHolder(t)), true),
            new ListCriterion<>("regions", CmdCountryTitleList::getRequiredRegionCount,
                    (t, v) -> United.messenger().get("player.lists.values.required-regions", v), false));

    @Override
    protected Collection<String> getEntries() {
        return UnitedLandsTitlesConfig.get().uniqueTitles().keys();
    }

    @Override
    protected List<ListCriterion<String>> getCriteria() {
        return CRITERIA;
    }

    @Override
    protected String getEntryName(String entry) {
        return TitleManager.instance().getTitleName(entry);
    }

    @Override
    protected String getInfoCommand(String entry) {
        return "/country title info " + entry;
    }

    @Override
    protected String getListCommand() {
        return "/country title list";
    }

    @Override
    protected String getMessagePath() {
        return "player.lists.titles";
    }

    private static String getHolderName(String title) {
        var holder = TitleManager.instance().getUniqueTitleHolder(title);
        return holder == null ? null : holder.getCleanName().toLowerCase();
    }

    private static int getRequiredRegionCount(String title) {
        var config = UnitedLandsTitlesConfig.get().uniqueTitles().get(title);
        var primaryCount = config.primaryRegions() != null ? config.primaryRegions().size() : 0;
        return primaryCount + Math.max(0, config.requiredSecondaryRegions());
    }

    private static String describeHolder(String title) {
        var holder = TitleManager.instance().getUniqueTitleHolder(title);
        if (holder == null)
            return United.messenger().get("player.lists.values.unclaimed");
        return United.messenger().get("player.lists.values.held-by", holder.getCleanName());
    }

}
