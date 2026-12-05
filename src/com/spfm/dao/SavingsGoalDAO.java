package com.spfm.dao;

import com.mongodb.client.MongoCollection;
import com.mongodb.client.model.Filters;
import com.mongodb.client.model.Indexes;
import com.mongodb.client.model.Sorts;
import com.mongodb.client.model.Updates;
import com.mongodb.client.result.DeleteResult;
import com.mongodb.client.result.UpdateResult;
import com.spfm.config.MongoConfig;
import com.spfm.model.SavingsGoal;
import org.bson.Document;
import org.bson.types.ObjectId;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * MongoDB persistence operations for SavingsGoal documents.
 */
public class SavingsGoalDAO {

    private static final String COLLECTION = "savings_goals";
    private final MongoCollection<Document> collection;

    public SavingsGoalDAO() {
        this.collection = MongoConfig.getCollection(COLLECTION);
        collection.createIndex(Indexes.ascending("userId", "targetDate"));
    }

    public SavingsGoal create(SavingsGoal goal) {
        if (goal.getId() == null) {
            goal.setId(new ObjectId());
        }
        Instant now = Instant.now();
        goal.setCreatedAt(now);
        goal.setUpdatedAt(now);
        collection.insertOne(toDocument(goal));
        return goal;
    }

    public Optional<SavingsGoal> findByIdAndUserId(ObjectId goalId, ObjectId userId) {
        Document doc = collection.find(Filters.and(
                Filters.eq("_id", goalId),
                Filters.eq("userId", userId)
        )).first();
        return Optional.ofNullable(doc).map(this::fromDocument);
    }

    public List<SavingsGoal> findByUserId(ObjectId userId) {
        List<SavingsGoal> results = new ArrayList<>();
        for (Document doc : collection.find(Filters.eq("userId", userId))
                .sort(Sorts.ascending("targetDate"))) {
            results.add(fromDocument(doc));
        }
        return results;
    }

    public boolean updateProgress(ObjectId goalId, ObjectId userId, BigDecimal newCurrentAmount,
                                  SavingsGoal.GoalStatus newStatus) {
        UpdateResult res = collection.updateOne(
                Filters.and(Filters.eq("_id", goalId), Filters.eq("userId", userId)),
                Updates.combine(
                        Updates.set("currentAmount", BsonUtil.toDecimal128(newCurrentAmount)),
                        Updates.set("status", newStatus.name()),
                        Updates.set("updatedAt", BsonUtil.toDate(Instant.now()))
                )
        );
        return res.getMatchedCount() > 0;
    }

    public boolean updateStatus(ObjectId goalId, ObjectId userId, SavingsGoal.GoalStatus status) {
        UpdateResult res = collection.updateOne(
                Filters.and(Filters.eq("_id", goalId), Filters.eq("userId", userId)),
                Updates.combine(
                        Updates.set("status", status.name()),
                        Updates.set("updatedAt", BsonUtil.toDate(Instant.now()))
                )
        );
        return res.getMatchedCount() > 0;
    }

    public boolean deleteByIdAndUserId(ObjectId goalId, ObjectId userId) {
        DeleteResult res = collection.deleteOne(Filters.and(
                Filters.eq("_id", goalId),
                Filters.eq("userId", userId)
        ));
        return res.getDeletedCount() > 0;
    }

    private Document toDocument(SavingsGoal goal) {
        return new Document("_id", goal.getId())
                .append("userId", goal.getUserId())
                .append("goalName", goal.getGoalName())
                .append("targetAmount", BsonUtil.toDecimal128(goal.getTargetAmount()))
                .append("currentAmount", BsonUtil.toDecimal128(goal.getCurrentAmount()))
                .append("targetDate", BsonUtil.toDate(goal.getTargetDate()))
                .append("status", goal.getStatus().name())
                .append("createdAt", BsonUtil.toDate(goal.getCreatedAt()))
                .append("updatedAt", BsonUtil.toDate(goal.getUpdatedAt()));
    }

    private SavingsGoal fromDocument(Document doc) {
        SavingsGoal goal = new SavingsGoal();
        goal.setId(doc.getObjectId("_id"));
        goal.setUserId(doc.getObjectId("userId"));
        goal.setGoalName(doc.getString("goalName"));
        goal.setTargetAmount(BsonUtil.getBigDecimal(doc, "targetAmount"));
        goal.setCurrentAmount(BsonUtil.getBigDecimal(doc, "currentAmount"));
        goal.setTargetDate(BsonUtil.getLocalDate(doc, "targetDate"));
        goal.setStatus(BsonUtil.getEnum(doc, "status", SavingsGoal.GoalStatus.class, SavingsGoal.GoalStatus.ACTIVE));
        goal.setCreatedAt(BsonUtil.getInstant(doc, "createdAt"));
        goal.setUpdatedAt(BsonUtil.getInstant(doc, "updatedAt"));
        return goal;
    }
}
