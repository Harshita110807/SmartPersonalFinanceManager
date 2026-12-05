package com.spfm.model;

import org.bson.types.ObjectId;

import java.math.BigDecimal;
import java.time.Instant;

/**
 * Represents a monthly spending budget for a specific category.
 */
public class Budget {

    private ObjectId id;
    private ObjectId userId;
    private String category;
    private String monthYear; // Format: YYYY-MM
    private BigDecimal limitAmount;
    private int alertThresholdPercent;
    private Instant createdAt;
    private Instant updatedAt;

    public Budget() {
        this.limitAmount = BigDecimal.ZERO;
        this.alertThresholdPercent = 80;
        Instant now = Instant.now();
        this.createdAt = now;
        this.updatedAt = now;
    }

    public Budget(ObjectId userId, String category, String monthYear,
                  BigDecimal limitAmount, int alertThresholdPercent) {
        this();
        this.userId = userId;
        this.category = category;
        this.monthYear = monthYear;
        this.limitAmount = (limitAmount != null) ? limitAmount : BigDecimal.ZERO;
        this.alertThresholdPercent = alertThresholdPercent;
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

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public String getMonthYear() {
        return monthYear;
    }

    public void setMonthYear(String monthYear) {
        this.monthYear = monthYear;
    }

    public BigDecimal getLimitAmount() {
        return limitAmount;
    }

    public void setLimitAmount(BigDecimal limitAmount) {
        this.limitAmount = limitAmount;
    }

    public int getAlertThresholdPercent() {
        return alertThresholdPercent;
    }

    public void setAlertThresholdPercent(int alertThresholdPercent) {
        this.alertThresholdPercent = alertThresholdPercent;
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
