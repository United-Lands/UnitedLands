package org.unitedlands.unitedlands.utils;

import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import org.unitedlands.unitedlands.UnitedLands;
import org.unitedlands.unitedlands.classes.GeopolAttributeDefinition;
import org.unitedlands.unitedlands.classes.GeopolAttributeModifier;
import org.unitedlands.unitedlands.classes.GeopolAttributeModifier.Mode;
import org.unitedlands.unitedlands.classes.GeopolAttributeScope;
import org.unitedlands.unitedlands.managers.GeopolAttributeManager;
import org.unitedlands.utils.United;

import net.kyori.adventure.audience.Audience;

public final class GeopolModifierFormatter {

    private static final String MESSAGE_PATH_PREFIX = "geopol-modifiers.";

    private GeopolModifierFormatter() {
    }

    public static List<String> describe(Audience target, GeopolAttributeScope scope,
            List<GeopolAttributeModifier> modifiers) {
        var lines = new ArrayList<String>();
        for (var modifier : modifiers)
            lines.addAll(describe(target, scope, modifier));
        return lines;
    }

    public static List<String> describe(Audience target, GeopolAttributeScope scope, GeopolAttributeModifier modifier) {
        var definition = GeopolAttributeManager.instance().getDefinition(scope, modifier.getAttributeKey());
        var name = definition != null ? definition.getDisplayName(target)
                : "<error>" + modifier.getAttributeKey() + "?</error>";
        var mode = modifier.getMode();

        var lines = new ArrayList<String>();
        addLine(lines, target, definition, "value", modifier.getValueModifier(), mode, name);
        addLine(lines, target, definition, mode == Mode.MULTIPLY ? "daily-change-multiply" : "daily-change",
                modifier.getDailyChangeModifier(), mode, name);
        addLine(lines, target, definition, "daily-change-ceiling", modifier.getDailyChangeCeilingModifier(), mode,
                name);
        addLine(lines, target, definition, "daily-change-floor", modifier.getDailyChangeFloorModifier(), mode, name);
        return lines;
    }

    private static void addLine(List<String> lines, Audience target, GeopolAttributeDefinition definition,
            String template, Double value, Mode mode, String name) {
        if (value == null || mode == null || isNeutral(value, mode))
            return;

        var amount = mode == Mode.ADD ? signed(value) : signed((value - 1d) * 100d) + "%";
        lines.add(United.messenger().get(target, MESSAGE_PATH_PREFIX + template, UnitedLands.instance(),
                colorize(amount, value, mode, definition), name));
    }

    private static boolean isNeutral(double value, Mode mode) {
        return mode == Mode.ADD ? value == 0d : value == 1d;
    }

    private static String colorize(String amount, double value, Mode mode, GeopolAttributeDefinition definition) {
        if (definition == null)
            return amount;
        var increase = mode == Mode.ADD ? value > 0d : value > 1d;
        var tag = increase != definition.lowerIsBetter() ? "success" : "error";
        return "<" + tag + ">" + amount + "</" + tag + ">";
    }

    private static String signed(double value) {
        var formatted = new DecimalFormat("0.##", DecimalFormatSymbols.getInstance(Locale.ROOT)).format(value);
        return value > 0d ? "+" + formatted : formatted;
    }

}
