package org.unitedlands.unitedlands.classes.events.country;

import java.math.BigDecimal;

import org.bukkit.command.CommandSender;
import org.bukkit.event.HandlerList;
import org.unitedlands.classes.events.UnitedLandsPreActionEvent;
import org.unitedlands.unitedlands.classes.BankRecordTransactionType;
import org.unitedlands.unitedlands.classes.Country;

public class CountryPreWithdrawEvent extends UnitedLandsPreActionEvent {

    private static final HandlerList handlers = new HandlerList();

    private final Country country;
    private final BigDecimal amount;
    private final BankRecordTransactionType transactionType;

    public CountryPreWithdrawEvent(Country country, BigDecimal amount, BankRecordTransactionType transactionType, CommandSender initiator) {
        super(initiator);
        this.country = country;
        this.amount = amount;
        this.transactionType = transactionType;
    }

    public Country getCountry() {
        return country;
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
