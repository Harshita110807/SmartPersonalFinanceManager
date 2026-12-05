package com.spfm.model;

import org.bson.types.ObjectId;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

/**
 * Represents a scheduled recurring income or expense rule.
 */
public class RecurringTransaction {

    public enum Frequency {
        DAILY,
        WEEKLY,
        MONTHLY,
        YEARLY
    }

    private ObjectId id;
    private ObjectId userId;
    private ObjectId accountId;
    private String title;
    private Transaction.TransactionType type;
    private String category;
    private BigDecimal amount;
    private Frequency frequency;
    private LocalDate nextDueDate;
    private LocalDate lastProcessedDate;
    private boolean active;
    private Instant createdAt;

    public RecurringTransaction() {
        this.amount = BigDecimal.ZERO;
        this.active = true;
        this.createdAt = Instant.now();
    }

    public RecurringTransaction(ObjectId userId, ObjectId accountId, String title,
                                Transaction.TransactionType type, String category,
                                BigDecimal amount, Frequency frequency, LocalDate nextDueDate) {
        this();
        this.userId = userId;
        this.accountId = accountId;
        this.title = title;
        this.type = type;
        this.category = category;
        this.amount = (amount != null) ? amount : BigDecimal.ZERO;
        this.frequency = frequency;
        this.nextDueDate = nextDueDate;
    }

    public ObjectId getId() {
        return id;
    }

    public void setId(ObjectId id) {
        this.id = id;
    }

    public ObjectId getUserId() {
        return userId;
    }

    public void setUserId(ObjectId userId) {
        this.userId = userId;
    }

    public ObjectId getAccountId() {
        return accountId;
    }

    public void setAccountId(ObjectId accountId) {
        this.accountId = accountId;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public Transaction.TransactionType getType() {
        return type;
    }

    public void setType(Transaction.TransactionType type) {
        this.type = type;
    }

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public void setAmount(BigDecimal amount) {
        this.amount = amount;
    }

    public Frequency getFrequency() {
        return frequency;
    }

    public void setFrequency(Frequency frequency) {
        this.frequency = frequency;
    }

    public LocalDate getNextDueDate() {
        return nextDueDate;
    }

    public void setNextDueDate(LocalDate nextDueDate) {
        this.nextDueDate = nextDueDate;
    }

    public LocalDate getLastProcessedDate() {
        return lastProcessedDate;
    }

    public void setLastProcessedDate(LocalDate lastProcessedDate) {
        this.lastProcessedDate = lastProcessedDate;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }
}
