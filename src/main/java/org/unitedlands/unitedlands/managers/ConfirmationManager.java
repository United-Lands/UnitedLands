package org.unitedlands.unitedlands.managers;

import org.bukkit.entity.Player;
import java.time.Duration;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import org.bukkit.Bukkit;
import org.bukkit.scheduler.BukkitTask;
import org.unitedlands.unitedlands.UnitedLands;
import org.unitedlands.unitedlands.classes.Confirmation;
import org.unitedlands.unitedlands.classes.events.ConfirmationPreExecuteEvent;
import org.unitedlands.unitedlands.classes.configs.UnitedLandsConfig;
import org.unitedlands.utils.United;

public class ConfirmationManager {

    private static ConfirmationManager instance;

    public static ConfirmationManager instance() {
        return instance;
    }

    private final Map<UUID, Map<String, Confirmation>> pending = new ConcurrentHashMap<>();
    private final Map<UUID, BukkitTask> expiryTasks = new ConcurrentHashMap<>();

    public ConfirmationManager() {
        instance = this;
    }

    public boolean queueConfirmation(Confirmation confirmation) {

        var key = confirmation.getKey();
        if (key == null || key.isBlank()) {
            United.logger().error("Cannot process confirmation without key.", "UnitedLands");
            return false;
        }

        var receiverUuid = confirmation.getReceiverUuid();
        if (receiverUuid == null || confirmation.getSenderUuid() == null) {
            United.logger().error("Cannot process confirmation without sender and receiver.", "UnitedLands");
            return false;
        }

        var receiverConfirmations = pending.get(receiverUuid);
        var existing = receiverConfirmations != null ? receiverConfirmations.get(key) : null;

        if (confirmation.equals(existing))
            return true;

        if (existing != null) {
            if (isExpired(existing)) {
                expire(existing);
            } else if (existing.isSelfConfirmation() && confirmation.isSelfConfirmation()) {
                remove(existing);
            } else {
                var sender = confirmation.getSender();
                if (sender != null)
                    United.messenger().send(sender, "confirmation.receiver-busy", confirmation.getReceiverName());
                return false;
            }
        }

        pending.computeIfAbsent(receiverUuid, k -> new ConcurrentHashMap<>()).put(key, confirmation);
        scheduleExpiry(confirmation);

        if (!confirmation.isSelfConfirmation()) {
            var sender = confirmation.getSender();
            if (sender != null)
                United.messenger().send(sender, "confirmation.request-sent");
        }

        return true;
    }

    public void executeConfirmation(Confirmation confirmation) {
        if (!Bukkit.isPrimaryThread()) {
            Bukkit.getScheduler().runTask(UnitedLands.instance(), () -> executeConfirmation(confirmation));
            return;
        }

        if (!remove(confirmation))
            return;

        if (isExpired(confirmation)) {
            var receiver = confirmation.getReceiver();
            if (receiver != null)
                United.messenger().send(receiver, "confirmation.expired");
            notifySenderOfExpiry(confirmation);
            return;
        }

        var runnable = confirmation.getRunnable();
        if (runnable == null)
            return;

        var preExecuteEvent = new ConfirmationPreExecuteEvent(confirmation);
        preExecuteEvent.callEvent();
        if (preExecuteEvent.isCancelled()) {
            notifyBlocked(confirmation, preExecuteEvent.getCancelMessage());
            return;
        }

        try {
            var validator = confirmation.getValidator();
            if (validator != null && !validator.getAsBoolean())
                return;
            runnable.run();
        } catch (Exception ex) {
            United.logger().error("Error while executing confirmation '" + confirmation.getKey() + "': " + ex.getMessage(), "UnitedLands");
            ex.printStackTrace();
        }
    }

    private void notifyBlocked(Confirmation confirmation, String message) {
        var receiver = confirmation.getReceiver();
        if (receiver != null)
            sendBlocked(receiver, message);
        var sender = confirmation.getSender();
        if (sender != null && !confirmation.isSelfConfirmation())
            sendBlocked(sender, message);
    }

    private void sendBlocked(Player player, String message) {
        if (message != null)
            United.messenger().send(player, "general-errors.action-blocked", message);
        else
            United.messenger().send(player, "general-errors.action-blocked-unspecified");
    }

    public void rejectConfirmation(Confirmation confirmation) {
        if (confirmation == null)
            return;

        if (!Bukkit.isPrimaryThread()) {
            Bukkit.getScheduler().runTask(UnitedLands.instance(), () -> rejectConfirmation(confirmation));
            return;
        }

        if (!remove(confirmation))
            return;

        if (isExpired(confirmation)) {
            notifySenderOfExpiry(confirmation);
            return;
        }

        if (!confirmation.isSelfConfirmation()) {
            var sender = confirmation.getSender();
            if (sender != null)
                United.messenger().send(sender, "confirmation.request-rejected");
        }
    }

    public void clearConfirmations(UUID receiverUuid) {
        if (receiverUuid == null)
            return;

        var receiverConfirmations = pending.remove(receiverUuid);
        if (receiverConfirmations == null)
            return;

        for (var confirmation : receiverConfirmations.values())
            cancelExpiryTask(confirmation);
    }

    public Duration getTimeout() {
        var seconds = UnitedLandsConfig.get().general().confirmationTimeout();
        return seconds > 0 ? Duration.ofSeconds(seconds) : null;
    }

    private boolean isExpired(Confirmation confirmation) {
        var timeout = getTimeout();
        if (timeout == null)
            return false;
        return System.currentTimeMillis() - confirmation.getCreatedAt() >= timeout.toMillis();
    }

    private void scheduleExpiry(Confirmation confirmation) {
        var timeout = getTimeout();
        if (timeout == null)
            return;

        var ticks = Math.max(1L, timeout.toSeconds() * 20L);
        var task = Bukkit.getScheduler().runTaskLater(UnitedLands.instance(), () -> expire(confirmation), ticks);
        expiryTasks.put(confirmation.getId(), task);
    }

    private void expire(Confirmation confirmation) {
        if (!remove(confirmation))
            return;
        notifySenderOfExpiry(confirmation);
    }

    private void notifySenderOfExpiry(Confirmation confirmation) {
        if (confirmation.isSelfConfirmation())
            return;
        var sender = confirmation.getSender();
        if (sender != null)
            United.messenger().send(sender, "confirmation.request-expired", confirmation.getReceiverName());
    }

    private void cancelExpiryTask(Confirmation confirmation) {
        var task = expiryTasks.remove(confirmation.getId());
        if (task != null)
            task.cancel();
    }

    private boolean remove(Confirmation confirmation) {
        if (confirmation == null || confirmation.getReceiverUuid() == null || confirmation.getKey() == null)
            return false;

        cancelExpiryTask(confirmation);

        var receiverConfirmations = pending.get(confirmation.getReceiverUuid());
        if (receiverConfirmations == null)
            return false;

        var removed = receiverConfirmations.remove(confirmation.getKey(), confirmation);
        if (receiverConfirmations.isEmpty())
            pending.remove(confirmation.getReceiverUuid(), receiverConfirmations);
        return removed;
    }

}
