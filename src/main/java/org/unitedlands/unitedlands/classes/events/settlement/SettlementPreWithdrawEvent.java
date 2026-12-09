package org.unitedlands.unitedlands.classes.events.settlement;

import java.math.BigDecimal;

import org.bukkit.command.CommandSender;
import org.bukkit.event.HandlerList;
import org.unitedlands.classes.events.UnitedLandsPreActionEvent;
import org.unitedlands.unitedlands.classes.BankRecordTransactionType;
import org.unitedlands.unitedlands.classes.Settlement;

public class SettlementPreWithdrawEvent extends UnitedLandsPreActionEvent {

    private static final HandlerList handlers = new HandlerList();

    private final Settlement settlement;
    private final BigDecimal amount;
    private final BankRecordTransactionType transactionType;

    public SettlementPreWithdrawEvent(Settlement settlement, BigDecimal amount, BankRecordTransactionType transactionType, CommandSender initiator) {
        super(initiator);
        this.settlement = settlement;
        this.amount = amount;
        this.transactionType = transactionType;
    }

    public Settlement getSettlement() {
        return settlement;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public BankRecordTransactionType getTransactionType() {
        return transactionType;
    }

    @Override
    public HandlerList getHandlers() {
        return handlers;
    }

    public static HandlerList getHandlerList() {
        return handlers;
    }

}
