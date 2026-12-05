package com.spfm.model;

import org.bson.types.ObjectId;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

/**
 * Represents a user's savings goal and accumulated progress.
 */
public class SavingsGoal {

    public enum GoalStatus {
        ACTIVE,
        COMPLETED,
        PAUSED
    }

    private ObjectId id;
    private ObjectId userId;
    private String goalName;
    private BigDecimal targetAmount;
    private BigDecimal currentAmount;
    private LocalDate targetDate;
    private GoalStatus status;
    private Instant createdAt;
    private Instant updatedAt;

    public SavingsGoal() {
        this.targetAmount = BigDecimal.ZERO;
        this.currentAmount = BigDecimal.ZERO;
        this.status = GoalStatus.ACTIVE;
        Instant now = Instant.now();
        this.createdAt = now;
        this.updatedAt = now;
    }

    public SavingsGoal(ObjectId userId, String goalName, BigDecimal targetAmount,
                       BigDecimal currentAmount, LocalDate targetDate) {
        this();
        this.userId = userId;
        this.goalName = goalName;
        this.targetAmount = (targetAmount != null) ? targetAmount : BigDecimal.ZERO;
        this.currentAmount = (currentAmount != null) ? currentAmount : BigDecimal.ZERO;
        this.targetDate = targetDate;
        if (this.currentAmount.compareTo(this.targetAmount) >= 0
                && this.targetAmount.compareTo(BigDecimal.ZERO) > 0) {
            this.status = GoalStatus.COMPLETED;
        }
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

    public String getGoalName() {
        return goalName;
    }

    public void setGoalName(String goalName) {
        this.goalName = goalName;
    }

    public BigDecimal getTargetAmount() {
        return targetAmount;
    }

    public void setTargetAmount(BigDecimal targetAmount) {
        this.targetAmount = targetAmount;
    }

    public BigDecimal getCurrentAmount() {
        return currentAmount;
    }

    public void setCurrentAmount(BigDecimal currentAmount) {
        this.currentAmount = currentAmount;
    }

    public LocalDate getTargetDate() {
        return targetDate;
    }

    public void setTargetDate(LocalDate targetDate) {
        this.targetDate = targetDate;
    }

    public GoalStatus getStatus() {
        return status;
    }

    public void setStatus(GoalStatus status) {
        this.status = status;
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
