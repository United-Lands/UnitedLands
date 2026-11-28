package org.unitedlands.unitedlands.classes;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.BooleanSupplier;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.unitedlands.unitedlands.integrations.floodgate.FloodgateAPIIntegration;
import org.unitedlands.unitedlands.managers.ConfirmationManager;
import org.unitedlands.unitedlands.managers.IntegrationManager;
import org.unitedlands.utils.United;

import io.papermc.paper.dialog.Dialog;
import io.papermc.paper.registry.data.dialog.ActionButton;
import io.papermc.paper.registry.data.dialog.DialogBase;
import io.papermc.paper.registry.data.dialog.action.DialogAction;
import io.papermc.paper.registry.data.dialog.body.DialogBody;
import io.papermc.paper.registry.data.dialog.type.DialogType;
import net.kyori.adventure.audience.Audience;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickCallback;

public class Confirmation {

    private final UUID id = UUID.randomUUID();
    private final long createdAt = System.currentTimeMillis();

    private Runnable runnable;
    private BooleanSupplier validator;
    private String title;
    private Map<String, String> replacements;
    private String key;
    private UUID senderUuid;
    private UUID receiverUuid;
    private String receiverName;

    public Confirmation(String key) {
        this.key = key;
    }

    public UUID getId() {
        return id;
    }

    public long getCreatedAt() {
        return createdAt;
    }

    public Runnable getRunnable() {
        return runnable;
    }

    public Confirmation setRunnable(Runnable runnable) {
        this.runnable = runnable;
        return this;
    }

    public BooleanSupplier getValidator() {
        return validator;
    }

    public Confirmation setValidator(BooleanSupplier validator) {
        this.validator = validator;
        return this;
    }

    public String getTitle() {
        return title;
    }

    public String getFilledTitle() {
        if (title != null && replacements != null) {
            var filled = title;
            for (var entry : replacements.entrySet()) {
                filled = filled.replace("{" + entry.getKey() + "}", entry.getValue());
            }
            return filled;
        }
        return title;
    }

    public Confirmation setTitle(String title) {
        this.title = title;
        return this;
    }

    public Map<String, String> getReplacements() {
        return replacements;
    }

    public Confirmation setReplacements(Map<String, String> replacements) {
        this.replacements = replacements;
        return this;
    }

    public String getKey() {
        return key;
    }

    public UUID getSenderUuid() {
        return senderUuid;
    }

    public Player getSender() {
        return senderUuid != null ? Bukkit.getPlayer(senderUuid) : null;
    }

    public Confirmation setSender(Player sender) {
        this.senderUuid = sender != null ? sender.getUniqueId() : null;
        return this;
    }

    public UUID getReceiverUuid() {
        return receiverUuid;
    }

    public Player getReceiver() {
        return receiverUuid != null ? Bukkit.getPlayer(receiverUuid) : null;
    }

    public String getReceiverName() {
        return receiverName;
    }

    public Confirmation setReceiver(Player receiver) {
        this.receiverUuid = receiver != null ? receiver.getUniqueId() : null;
        this.receiverName = receiver != null ? receiver.getName() : null;
        return this;
    }

    public Audience getParticipants() {
        List<Audience> participants = new ArrayList<>();
        var sender = getSender();
        if (sender != null)
            participants.add(sender);
        var receiver = getReceiver();
        if (receiver != null && !isSelfConfirmation())
            participants.add(receiver);
        return Audience.audience(participants);
    }

    public boolean isSelfConfirmation() {
        return senderUuid != null && senderUuid.equals(receiverUuid);
    }

    public void send() {
        var receiver = getReceiver();
        if (senderUuid == null || receiver == null)
            return;

        if (!ConfirmationManager.instance().queueConfirmation(this))
            return;

        if (!IntegrationManager.instance().useFloodgate()) {
            sendJavaDialog(receiver);
        } else {
            var floodgate = new FloodgateAPIIntegration();
            if (!floodgate.isBedrockPlayer(receiver))
                sendJavaDialog(receiver);
            else {
                floodgate.sendConfirmationPanel(receiver, this);
            }
        }

    }

    public void sendJavaDialog(Player receiver) {

        List<DialogBody> dialogBody = new ArrayList<>();
        var miniMessage = United.miniMessage().get();

        dialogBody.add(DialogBody.plainMessage(miniMessage.deserialize(getFilledTitle())));

        var callbackOptions = ClickCallback.Options.builder().uses(1);
        var timeout = ConfirmationManager.instance().getTimeout();
        if (timeout != null)
            callbackOptions.lifetime(timeout.plusMinutes(1));
        var options = callbackOptions.build();

        Dialog dialog = Dialog.create(builder -> builder.empty().base(DialogBase.builder(Component.text("Confirmation")).body(dialogBody).build())
                .type(DialogType.confirmation(ActionButton.builder(Component.text("Approve")).action(DialogAction.customClick((view, audience) -> {
                    ConfirmationManager.instance().executeConfirmation(this);
                }, options)).build(),
                        ActionButton.builder(Component.text("Cancel")).action(DialogAction.customClick((view, audience) -> {
                            ConfirmationManager.instance().rejectConfirmation(this);
                        }, options)).build())));

        receiver.showDialog(dialog);
    }

    @Override
    public int hashCode() {
        return id.hashCode();
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj)
            return true;
        if (!(obj instanceof Confirmation other))
            return false;
        return id.equals(other.id);
    }

}
