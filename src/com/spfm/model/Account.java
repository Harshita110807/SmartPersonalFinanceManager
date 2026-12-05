package com.spfm.model;

import org.bson.types.ObjectId;

import java.math.BigDecimal;
import java.time.Instant;

/**
 * Represents a user's financial account or wallet.
 */
public class Account {

    public enum AccountType {
        CASH,
        BANK,
        CREDIT_CARD,
        SAVINGS,
        INVESTMENT
    }

    private ObjectId id;
    private ObjectId userId;
    private String accountName;
    private AccountType accountType;
    private String institution;
    private BigDecimal balance;
    private Instant createdAt;
    private Instant updatedAt;

    public Account() {
        this.balance = BigDecimal.ZERO;
        Instant now = Instant.now();
        this.createdAt = now;
        this.updatedAt = now;
    }

    public Account(ObjectId userId, String accountName, AccountType accountType,
                   String institution, BigDecimal balance) {
        this();
        this.userId = userId;
        this.accountName = accountName;
        this.accountType = accountType;
        this.institution = institution;
        this.balance = (balance != null) ? balance : BigDecimal.ZERO;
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

    public String getAccountName() {
        return accountName;
    }

    public void setAccountName(String accountName) {
        this.accountName = accountName;
    }

    public AccountType getAccountType() {
        return accountType;
    }

    public void setAccountType(AccountType accountType) {
        this.accountType = accountType;
    }

    public String getInstitution() {
        return institution;
    }

    public void setInstitution(String institution) {
        this.institution = institution;
    }

    public BigDecimal getBalance() {
        return balance;
    }

    public void setBalance(BigDecimal balance) {
        this.balance = balance;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(Instant updatedAt) {
        this.updatedAt = updatedAt;
    }
}
