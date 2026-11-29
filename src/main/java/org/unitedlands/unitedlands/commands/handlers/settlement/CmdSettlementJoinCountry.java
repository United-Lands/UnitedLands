package org.unitedlands.unitedlands.commands.handlers.settlement;

import java.util.List;

import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.unitedlands.annotations.UnitedSubCommand;
import org.unitedlands.unitedlands.classes.Confirmation;
import org.unitedlands.unitedlands.classes.Country;
import org.unitedlands.unitedlands.classes.events.settlement.SettlementPreJoinCountryEvent;
import org.unitedlands.unitedlands.classes.commandhandlers.SettlementCommandHandler;

import org.unitedlands.utils.United;

@UnitedSubCommand(
        parent = CmdSettlement.class,
        name = "joincountry",
        description = "Joins the region's country with a settlement",
        usage = "/settlement joincountry",
        playerOnly = true
)
public class CmdSettlementJoinCountry extends SettlementCommandHandler {

    @Override
    public List<String> handleTab(CommandSender sender, String[] args) {
        return null;
    }

    @Override
    public void handleCommand(CommandSender sender, String[] args) {

        var context = validate(sender, "settlement.joincountry");
        if (context == null)
            return;

        var country = checkJoin(context);
        if (country == null)
            return;

        Confirmation join = new Confirmation("country-join");
        join.setValidator(() -> {
            if (!revalidate(context, "settlement.joincountry"))
                return false;
            var currentCountry = checkJoin(context);
            if (currentCountry == null)
                return false;
            if (!country.equals(currentCountry)) {
                United.messenger().send(context.player(), "confirmation.conditions-changed");
                return false;
            }
            return true;
        });
        join.setRunnable(() -> {

            context.settlement().setCountry(country);
            context.settlement().saveAndRender();

            country.addSettlement(context.settlement());

            United.messenger().send(Bukkit.getServer(), "player.settlement.joincountry.broadcast-message", context.settlement().getCleanName(),
                    country.getCleanName());
        })
                .setTitle(United.messenger().get("player.settlement.joincountry.confirm", country.getCleanName()))
                .setSender(context.player())
                .setReceiver(context.player())
                .send();

    }

    private Country checkJoin(SettlementCommandHandlerContext context) {

        if (context.settlement().hasCountry()) {
            United.messenger().send(context.player(), "player.settlement.joincountry.already-in-country");
            return null;
        }

        if (!context.settlement().hasRegion()) {
            United.messenger().send(context.player(), "player.settlement.joincountry.no-region");
            return null;
        }

        var region = context.settlement().getRegion();
        if (!region.hasCountry()) {
            United.messenger().send(context.player(), "player.settlement.joincountry.no-country");
            return null;
        }

        var country = region.getCountry();
        if (country.isBankrupt()) {
            United.messenger().send(context.player(), "player.settlement.joincountry.country-bankrupt", country.getCleanName());
            return null;
        }

        var preJoinEvent = new SettlementPreJoinCountryEvent(context.settlement(), country);
        preJoinEvent.callEvent();
        if (preJoinEvent.isCancelled()) {
            if (preJoinEvent.getCancelMessage() != null)
                United.messenger().send(context.player(), "general-errors.action-blocked", preJoinEvent.getCancelMessage());
            return null;
        }

        return country;
    }

}
