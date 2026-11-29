package org.unitedlands.unitedlands.classes.events;

import org.bukkit.event.Cancellable;
import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;
import org.unitedlands.unitedlands.classes.Confirmation;

public class ConfirmationPreExecuteEvent extends Event implements Cancellable {

    private static final HandlerList handlers = new HandlerList();
    private boolean cancelled;
    private String cancelMessage;

    private final Confirmation confirmation;

    public ConfirmationPreExecuteEvent(Confirmation confirmation) {
        this.confirmation = confirmation;
    }

    public Confirmation getConfirmation() {
        return confirmation;
    }

    public String getCancelMessage() {
        return cancelMessage;
    }

    public void setCancelMessage(String cancelMessage) {
        this.cancelMessage = cancelMessage;
    }

    @Override
    public HandlerList getHandlers() {
        return handlers;
    }

    public static HandlerList getHandlerList() {
        return handlers;
    }

    @Override
    public boolean isCancelled() {
        return cancelled;
    }

    @Override
    public void setCancelled(boolean cancelled) {
        this.cancelled = cancelled;
    }

}
