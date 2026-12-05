package com.spfm.model;

import org.bson.types.ObjectId;

import java.math.BigDecimal;
import java.time.Instant;

/**
 * Represents a registered user of the Smart Personal Finance Manager.
 */
public class User {

    private ObjectId id;
    private String username;
    private String email;
    private String fullName;
    private String passwordHash;
    private String currency;
    private BigDecimal monthlyIncomeTarget;
    private Instant createdAt;
    private Instant updatedAt;

    public User() {
        this.currency = "INR";
        this.monthlyIncomeTarget = BigDecimal.ZERO;
        Instant now = Instant.now();
        this.createdAt = now;
        this.updatedAt = now;
    }

    public User(String username, String email, String fullName, String passwordHash,
                String currency, BigDecimal monthlyIncomeTarget) {
        this();
        this.username = username;
        this.email = email;
        this.fullName = fullName;
        this.passwordHash = passwordHash;
        this.currency = (currency != null && !currency.isBlank()) ? currency.toUpperCase() : "INR";
        this.monthlyIncomeTarget = (monthlyIncomeTarget != null) ? monthlyIncomeTarget : BigDecimal.ZERO;
    }

    public ObjectId getId() {
        return id;
    }

    public void setId(ObjectId id) {
        this.id = id;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getFullName() {
        return fullName;
    }

    public void setFullName(String fullName) {
        this.fullName = fullName;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public void setPasswordHash(String passwordHash) {
        this.passwordHash = passwordHash;
    }

    public String getCurrency() {
        return currency;
    }

    public void setCurrency(String currency) {
        this.currency = currency;
    }

    public BigDecimal getMonthlyIncomeTarget() {
        return monthlyIncomeTarget;
    }

    public void setMonthlyIncomeTarget(BigDecimal monthlyIncomeTarget) {
        this.monthlyIncomeTarget = monthlyIncomeTarget;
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
