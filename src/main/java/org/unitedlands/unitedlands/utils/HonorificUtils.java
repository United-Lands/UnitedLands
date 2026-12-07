package org.unitedlands.unitedlands.utils;

import java.util.Arrays;

import org.bukkit.command.CommandSender;
import org.unitedlands.unitedlands.classes.configs.UnitedLandsConfig;
import org.unitedlands.utils.United;

public final class HonorificUtils {

    private HonorificUtils() {
    }

    public static String join(String[] args, int from) {
        return String.join(" ", Arrays.copyOfRange(args, from, args.length)).trim();
    }

    public static boolean isClear(String input) {
        return input.equalsIgnoreCase("none");
    }

    public static String parse(CommandSender sender, String input, boolean admin) {

        if (!admin && TagUtils.containsIllegalPlayerCharacters(input)) {
            United.messenger().send(sender, "general-errors.illegal-characters", TagUtils.escape(input));
            return null;
        }

        var honorific = TagUtils.format(input);
        var length = TagUtils.visibleLength(honorific);
        if (length == 0) {
            United.messenger().send(sender, "general-errors.honorific-empty");
            return null;
        }

        var maxLength = UnitedLandsConfig.get().general().maxHonorificLength();
        if (!admin && length > maxLength) {
            United.messenger().send(sender, "general-errors.honorific-too-long", String.valueOf(maxLength));
            return null;
        }

        return honorific;
    }

}
