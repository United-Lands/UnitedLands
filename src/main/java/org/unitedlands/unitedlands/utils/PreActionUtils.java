package org.unitedlands.unitedlands.utils;

import org.unitedlands.classes.events.UnitedLandsPreActionEvent;
import org.unitedlands.utils.United;

public final class PreActionUtils {

    private PreActionUtils() {
    }

    public static boolean call(UnitedLandsPreActionEvent event) {
        event.callEvent();
        if (!event.isCancelled())
            return true;

        var initiator = event.getInitiator();
        if (initiator != null) {
            if (event.getCancelMessage() != null)
                United.messenger().send(initiator, "general-errors.action-blocked", event.getCancelMessage());
            else
                United.messenger().send(initiator, "general-errors.action-blocked-unspecified");
        }
        return false;
    }

}
