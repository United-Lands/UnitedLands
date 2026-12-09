package org.unitedlands.unitedlands.classes.events;

import org.bukkit.event.HandlerList;
import org.unitedlands.classes.events.UnitedLandsPreActionEvent;
import org.unitedlands.unitedlands.classes.Confirmation;

public class ConfirmationPreExecuteEvent extends UnitedLandsPreActionEvent {

    private static final HandlerList handlers = new HandlerList();

    private final Confirmation confirmation;

    public ConfirmationPreExecuteEvent(Confirmation confirmation) {
        super(confirmation.getSender());
        this.confirmation = confirmation;
    }

    public Confirmation getConfirmation() {
        return confirmation;
    }

    @Override
    public HandlerList getHandlers() {
        return handlers;
    }

    public static HandlerList getHandlerList() {
        return handlers;
    }

}
