package com.spfm.model;

import org.bson.types.ObjectId;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

/**
 * Represents a single financial transaction (income, expense, or transfer).
 */
public class Transaction {

    public enum TransactionType {
        INCOME,
        EXPENSE,
        TRANSFER
    }

    private ObjectId id;
    private ObjectId userId;
    private ObjectId accountId;
    private TransactionType type;
    private String category;
    private BigDecimal amount;
    private String description;
    private LocalDate transactionDate;
    private Instant createdAt;

    public Transaction() {
        this.amount = BigDecimal.ZERO;
        this.transactionDate = LocalDate.now();
        this.createdAt = Instant.now();
    }

    public Transaction(ObjectId userId, ObjectId accountId, TransactionType type,
                       String category, BigDecimal amount, String description,
                       LocalDate transactionDate) {
        this();
        this.userId = userId;
        this.accountId = accountId;
        this.type = type;
        this.category = category;
        this.amount = (amount != null) ? amount : BigDecimal.ZERO;
        this.description = description;
        this.transactionDate = (transactionDate != null) ? transactionDate : LocalDate.now();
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

    public TransactionType getType() {
        return type;
    }

    public void setType(TransactionType type) {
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

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public LocalDate getTransactionDate() {
        return transactionDate;
    }

    public void setTransactionDate(LocalDate transactionDate) {
        this.transactionDate = transactionDate;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }
}
