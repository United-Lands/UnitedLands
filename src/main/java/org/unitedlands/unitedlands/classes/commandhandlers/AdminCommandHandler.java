package org.unitedlands.unitedlands.classes.commandhandlers;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.List;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.unitedlands.registrars.command.UnitedCommandExecutor;
import org.unitedlands.unitedlands.classes.Citizen;
import org.unitedlands.unitedlands.classes.Country;
import org.unitedlands.unitedlands.classes.GeopolAttributeModifier;
import org.unitedlands.unitedlands.classes.GeopolObject;
import org.unitedlands.unitedlands.classes.Region;
import org.unitedlands.unitedlands.classes.Settlement;
import org.unitedlands.unitedlands.classes.SettlementChunk;

import org.unitedlands.unitedlands.managers.GeopolAttributeManager;
import org.unitedlands.unitedlands.managers.UnitedLandsDataManager;
import org.unitedlands.unitedlands.managers.PermissionManager;
import org.unitedlands.unitedlands.utils.ColorUtils;
import org.unitedlands.unitedlands.utils.CoordinateUtils;
import org.unitedlands.utils.United;

public class AdminCommandHandler implements UnitedCommandExecutor {

    private static final int MAX_BANK_RECORD_MESSAGE_LENGTH = 255;

    @Override
    public void handleCommand(CommandSender arg0, String[] arg1) {

    }

    @Override
    public List<String> handleTab(CommandSender arg0, String[] arg1) {
        return null;
    }

    protected Country getCountry(CommandSender sender, String name) {
        var country = UnitedLandsDataManager.instance().getCountry(name);
        if (country == null) {
            United.messenger().send(sender, "general-errors.country-not-found", name);
            return null;
        }
        return country;
    }

    protected Region getRegion(CommandSender sender, String name) {
        var region = UnitedLandsDataManager.instance().getRegion(name);
        if (region == null) {
            United.messenger().send(sender, "general-errors.region-not-found", name);
            return null;
        }
        return region;
    }

    protected Settlement getSettlement(CommandSender sender, String name) {
        var settlement = UnitedLandsDataManager.instance().getSettlement(name);
        if (settlement == null) {
            United.messenger().send(sender, "general-errors.settlement-not-found", name);
            return null;
        }
        return settlement;
    }

    protected SettlementChunk getSettlementChunk(Player player) {
        var coordinates = CoordinateUtils.locationToChunkCoordinates(player.getLocation());
        var settlementChunk = UnitedLandsDataManager.instance().getSettlementChunk(coordinates);
        if (settlementChunk == null) {
            United.messenger().send(player, "general-errors.not-in-claim");
            return null;
        }
        return settlementChunk;
    }

    protected Citizen getCitizen(CommandSender player, String name) {
        var citizen = UnitedLandsDataManager.instance().getCitizen(name);
        if (citizen == null) {
            United.messenger().send(player, "general-errors.citizen-not-found", name);
            return null;
        }
        return citizen;
    }

    protected BigDecimal parseAmount(CommandSender sender, String input) {
        BigDecimal amount;
        try {
            amount = new BigDecimal(input);
        } catch (NumberFormatException ex) {
            United.messenger().send(sender, "general-errors.wrong-number-format", input);
            return null;
        }
        if (amount.signum() <= 0) {
            United.messenger().send(sender, "general-errors.amount-not-positive");
            return null;
        }
        return amount;
    }

    protected String buildTransactionReason(CommandSender sender, String[] args, int reasonStart) {
        var prefix = sender.getName();
        if (args.length <= reasonStart)
            return prefix;

        var reason = String.join(" ", Arrays.copyOfRange(args, reasonStart, args.length));
        if (ColorUtils.containsFormattingCharacters(reason)) {
            United.messenger().send(sender, "general-errors.illegal-characters", ColorUtils.escapeMiniMessage(reason));
            return null;
        }

        var maxReasonLength = MAX_BANK_RECORD_MESSAGE_LENGTH - prefix.length() - 2;
        if (reason.length() > maxReasonLength) {
            United.messenger().send(sender, "general-errors.text-too-long", String.valueOf(maxReasonLength));
            return null;
        }
        return prefix + ": " + reason;
    }

    protected boolean hasPermission(Player player) {
        if (!PermissionManager.instance().hasGlobalOverrides(player)) {
            United.messenger().send((Player) player, "general-errors.no-permission");
            return false;
        }
        return true;
    }

    protected void sendModifierList(CommandSender sender, GeopolObject target) {
        United.messenger().sendRaw(sender, "<aqua><bold>" + target.getCleanName() + " Modifiers</bold></aqua>");

        var savedModifiers = target.getAttributeModifiers();
        if (savedModifiers != null) {
            for (var mod : savedModifiers)
                United.messenger().sendRaw(sender, formatModifier(mod));
        }

        for (var mod : GeopolAttributeManager.instance().getProvidedModifiers(target))
            United.messenger().sendRaw(sender, "<gray>[read-only]</gray> " + formatModifier(mod));
    }

    private static String formatModifier(GeopolAttributeModifier mod) {
        return "<bold>" + mod.getAttributeKey() + "</bold> - Modifier key: " + mod.getModifierKey() + " | Mode: " + mod.getMode()
                + " | Value modifier: " + formatModifierValue(mod.getValueModifier())
                + " | Daily change ceiling modifier: " + formatModifierValue(mod.getDailyChangeCeilingModifier())
                + " | Daily change floor modifier: " + formatModifierValue(mod.getDailyChangeFloorModifier())
                + " | Daily change modifier: " + formatModifierValue(mod.getDailyChangeModifier());
    }

    private static String formatModifierValue(Double value) {
        return value == null ? "-" : value.toString();
    }

}
