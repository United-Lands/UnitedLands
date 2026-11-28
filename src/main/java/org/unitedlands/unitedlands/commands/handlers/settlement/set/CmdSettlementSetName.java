package org.unitedlands.unitedlands.commands.handlers.settlement.set;

import org.unitedlands.unitedlands.utils.NameUtils;
import java.util.List;
import org.bukkit.command.CommandSender;
import org.unitedlands.annotations.UnitedSubCommand;
import org.unitedlands.unitedlands.classes.commandhandlers.SettlementCommandHandler;
import org.unitedlands.utils.United;

@UnitedSubCommand(
        parent = CmdSettlementSet.class,
        name = "name",
        description = "Sets the settlement name",
        usage = "/settlement set name <new_name>",
        playerOnly = true
)
public class CmdSettlementSetName extends SettlementCommandHandler {

    @Override
    public void handleCommand(CommandSender sender, String[] args) {

        if (args.length != 1) {
            sendUsage(sender);
            return;
        }

        var context = validate(sender, "settlement.setname");
        if (context == null)
            return;

        if (!NameUtils.checkSettlementName(sender, args[0], context.settlement()))
            return;

        var oldname = context.settlement().getName();

        context.settlement().setName(args[0]);
        context.settlement().saveAndRender();

        United.messenger().send(context.player(), "player.settlement.setname.success", oldname, context.settlement().getName());
    }

    @Override
    public List<String> handleTab(CommandSender sender, String[] args) {
        return null;
    }

}
