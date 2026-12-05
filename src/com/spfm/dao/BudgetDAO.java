package com.spfm.dao;

import com.mongodb.client.MongoCollection;
import com.mongodb.client.model.Filters;
import com.mongodb.client.model.IndexOptions;
import com.mongodb.client.model.Indexes;
import com.mongodb.client.model.Sorts;
import com.mongodb.client.model.UpdateOptions;
import com.mongodb.client.model.Updates;
import com.mongodb.client.result.DeleteResult;
import com.spfm.config.MongoConfig;
import com.spfm.model.Budget;
import org.bson.Document;
import org.bson.types.ObjectId;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * MongoDB persistence operations for monthly Budget documents.
 */
public class BudgetDAO {

    private static final String COLLECTION = "budgets";
    private final MongoCollection<Document> collection;

    public BudgetDAO() {
        this.collection = MongoConfig.getCollection(COLLECTION);
        collection.createIndex(
                Indexes.compoundIndex(
                        Indexes.ascending("userId"),
                        Indexes.ascending("monthYear"),
                        Indexes.ascending("category")
                ),
                new IndexOptions().unique(true)
        );
    }

    public Budget upsert(Budget budget) {
        Instant now = Instant.now();
        collection.updateOne(
                Filters.and(
                        Filters.eq("userId", budget.getUserId()),
                        Filters.eq("monthYear", budget.getMonthYear()),
                        Filters.eq("category", budget.getCategory())
                ),
                Updates.combine(
                        Updates.set("limitAmount", BsonUtil.toDecimal128(budget.getLimitAmount())),
                        Updates.set("alertThresholdPercent", budget.getAlertThresholdPercent()),
                        Updates.set("updatedAt", BsonUtil.toDate(now)),
                        Updates.setOnInsert("_id", budget.getId() != null ? budget.getId() : new ObjectId()),
                        Updates.setOnInsert("userId", budget.getUserId()),
                        Updates.setOnInsert("monthYear", budget.getMonthYear()),
                        Updates.setOnInsert("category", budget.getCategory()),
                        Updates.setOnInsert("createdAt", BsonUtil.toDate(now))
                ),
                new UpdateOptions().upsert(true)
        );

        return findByUserIdCategoryMonth(budget.getUserId(), budget.getCategory(), budget.getMonthYear())
                .orElse(budget);
    }

    public Optional<Budget> findByUserIdCategoryMonth(ObjectId userId, String category, String monthYear) {
        Document doc = collection.find(Filters.and(
                Filters.eq("userId", userId),
                Filters.eq("category", category),
                Filters.eq("monthYear", monthYear)
        )).first();
        return Optional.ofNullable(doc).map(this::fromDocument);
    }

    public List<Budget> findByUserIdAndMonth(ObjectId userId, String monthYear) {
        List<Budget> results = new ArrayList<>();
        for (Document doc : collection.find(Filters.and(
                        Filters.eq("userId", userId),
                        Filters.eq("monthYear", monthYear)))
                .sort(Sorts.ascending("category"))) {
            results.add(fromDocument(doc));
        }
        return results;
    }

    public boolean deleteByIdAndUserId(ObjectId budgetId, ObjectId userId) {
        DeleteResult res = collection.deleteOne(Filters.and(
                Filters.eq("_id", budgetId),
                Filters.eq("userId", userId)
        ));
        return res.getDeletedCount() > 0;
    }

    private Budget fromDocument(Document doc) {
        Budget budget = new Budget();
        budget.setId(doc.getObjectId("_id"));
        budget.setUserId(doc.getObjectId("userId"));
        budget.setCategory(doc.getString("category"));
        budget.setMonthYear(doc.getString("monthYear"));
        budget.setLimitAmount(BsonUtil.getBigDecimal(doc, "limitAmount"));
        Integer threshold = doc.getInteger("alertThresholdPercent");
        budget.setAlertThresholdPercent(threshold != null ? threshold : 80);
        budget.setCreatedAt(BsonUtil.getInstant(doc, "createdAt"));
        budget.setUpdatedAt(BsonUtil.getInstant(doc, "updatedAt"));
        return budget;
    }
}
