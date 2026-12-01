package org.unitedlands.unitedlands.commands.handlers.citizen;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.unitedlands.annotations.UnitedSubCommand;
import org.unitedlands.registrars.command.UnitedCommandExecutor;
import org.unitedlands.services.UnitedLanguageService;
import org.unitedlands.unitedlands.classes.configs.UnitedLandsConfig;
import org.unitedlands.unitedlands.utils.ColorUtils;
import org.unitedlands.utils.United;

@UnitedSubCommand(
    parent          = CmdCitizen.class,
    name            = "language",
    description     = "Sets your display language",
    usage           = "/citizen language [language|reset]",
    playerOnly      = true
)
public class CmdCitizenLanguage implements UnitedCommandExecutor {

    @Override
    public List<String> handleTab(CommandSender sender, String[] args) {
        if (args.length == 1) {
            var options = new ArrayList<>(getLanguages());
            options.add("reset");
            return options;
        }
        return null;
    }

    @Override
    public void handleCommand(CommandSender sender, String[] args) {
        var player = (Player) sender;
        var service = Bukkit.getServicesManager().load(UnitedLanguageService.class);
        if (service == null)
            return;

        var languages = getLanguages();
        var available = String.join(", ", languages);

        if (args.length == 0) {
            var locale = service.getLocale(player.getUniqueId());
            var current = locale != null
                    ? locale.toLanguageTag()
                    : United.messenger().get(sender, "player.language.client-default");
            United.messenger().send(sender, "player.language.current", current, available);
            return;
        }

        var input = args[0].toLowerCase(Locale.ROOT);

        if (input.equals("reset")) {
            service.setLocale(player.getUniqueId(), null);
            United.messenger().send(sender, "player.language.reset");
            return;
        }

        if (!languages.contains(input)) {
            United.messenger().send(sender, "player.language.invalid", ColorUtils.escapeMiniMessage(args[0]), available);
            return;
        }

        service.setLocale(player.getUniqueId(), Locale.forLanguageTag(input));
        United.messenger().send(sender, "player.language.set", input);
    }

    private List<String> getLanguages() {
        var languages = UnitedLandsConfig.get().general().languages();
        if (languages == null)
            return List.of();
        return languages.stream().map(l -> l.toLowerCase(Locale.ROOT)).toList();
    }

}
