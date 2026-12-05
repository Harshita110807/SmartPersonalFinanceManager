package com.spfm.dao;

import com.mongodb.client.MongoCollection;
import com.mongodb.client.model.Filters;
import com.mongodb.client.model.Indexes;
import com.mongodb.client.model.Sorts;
import com.mongodb.client.model.Updates;
import com.mongodb.client.result.DeleteResult;
import com.mongodb.client.result.UpdateResult;
import com.spfm.config.MongoConfig;
import com.spfm.model.RecurringTransaction;
import com.spfm.model.Transaction;
import org.bson.Document;
import org.bson.types.ObjectId;

import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * MongoDB persistence operations for RecurringTransaction rules.
 */
public class RecurringTransactionDAO {

    private static final String COLLECTION = "recurring_transactions";
    private final MongoCollection<Document> collection;

    public RecurringTransactionDAO() {
        this.collection = MongoConfig.getCollection(COLLECTION);
        collection.createIndex(Indexes.compoundIndex(
                Indexes.ascending("userId"),
                Indexes.ascending("active"),
                Indexes.ascending("nextDueDate")
        ));
    }

    public RecurringTransaction create(RecurringTransaction rule) {
        if (rule.getId() == null) {
            rule.setId(new ObjectId());
        }
        if (rule.getCreatedAt() == null) {
            rule.setCreatedAt(Instant.now());
        }
        collection.insertOne(toDocument(rule));
        return rule;
    }

    public Optional<RecurringTransaction> findByIdAndUserId(ObjectId ruleId, ObjectId userId) {
        Document doc = collection.find(Filters.and(
                Filters.eq("_id", ruleId),
                Filters.eq("userId", userId)
        )).first();
        return Optional.ofNullable(doc).map(this::fromDocument);
    }

    public List<RecurringTransaction> findByUserId(ObjectId userId) {
        List<RecurringTransaction> results = new ArrayList<>();
        for (Document doc : collection.find(Filters.eq("userId", userId))
                .sort(Sorts.ascending("nextDueDate"))) {
            results.add(fromDocument(doc));
        }
        return results;
    }

    public List<RecurringTransaction> findDueRules(ObjectId userId, LocalDate upToDate) {
        List<RecurringTransaction> results = new ArrayList<>();
        for (Document doc : collection.find(Filters.and(
                        Filters.eq("userId", userId),
                        Filters.eq("active", true),
                        Filters.lte("nextDueDate", BsonUtil.toDate(upToDate))))
                .sort(Sorts.ascending("nextDueDate"))) {
            results.add(fromDocument(doc));
        }
        return results;
    }

    public boolean updateScheduleAfterRun(ObjectId ruleId, ObjectId userId,
                                          LocalDate lastProcessedDate, LocalDate nextDueDate) {
        UpdateResult res = collection.updateOne(
                Filters.and(Filters.eq("_id", ruleId), Filters.eq("userId", userId)),
                Updates.combine(
                        Updates.set("lastProcessedDate", BsonUtil.toDate(lastProcessedDate)),
                        Updates.set("nextDueDate", BsonUtil.toDate(nextDueDate))
                )
        );
        return res.getMatchedCount() > 0;
    }

    public boolean setActive(ObjectId ruleId, ObjectId userId, boolean active) {
        UpdateResult res = collection.updateOne(
                Filters.and(Filters.eq("_id", ruleId), Filters.eq("userId", userId)),
                Updates.set("active", active)
        );
        return res.getMatchedCount() > 0;
    }

    public boolean deleteByIdAndUserId(ObjectId ruleId, ObjectId userId) {
        DeleteResult res = collection.deleteOne(Filters.and(
                Filters.eq("_id", ruleId),
                Filters.eq("userId", userId)
        ));
        return res.getDeletedCount() > 0;
    }

    private Document toDocument(RecurringTransaction rule) {
        return new Document("_id", rule.getId())
                .append("userId", rule.getUserId())
                .append("accountId", rule.getAccountId())
                .append("title", rule.getTitle())
                .append("type", rule.getType().name())
                .append("category", rule.getCategory())
                .append("amount", BsonUtil.toDecimal128(rule.getAmount()))
                .append("frequency", rule.getFrequency().name())
                .append("nextDueDate", BsonUtil.toDate(rule.getNextDueDate()))
                .append("lastProcessedDate", BsonUtil.toDate(rule.getLastProcessedDate()))
                .append("active", rule.isActive())
                .append("createdAt", BsonUtil.toDate(rule.getCreatedAt()));
    }

    private RecurringTransaction fromDocument(Document doc) {
        RecurringTransaction rule = new RecurringTransaction();
        rule.setId(doc.getObjectId("_id"));
        rule.setUserId(doc.getObjectId("userId"));
        rule.setAccountId(doc.getObjectId("accountId"));
        rule.setTitle(doc.getString("title"));
        rule.setType(BsonUtil.getEnum(doc, "type", Transaction.TransactionType.class, Transaction.TransactionType.EXPENSE));
        rule.setCategory(doc.getString("category"));
        rule.setAmount(BsonUtil.getBigDecimal(doc, "amount"));
        rule.setFrequency(BsonUtil.getEnum(doc, "frequency", RecurringTransaction.Frequency.class, RecurringTransaction.Frequency.MONTHLY));
        rule.setNextDueDate(BsonUtil.getLocalDate(doc, "nextDueDate"));
        rule.setLastProcessedDate(BsonUtil.getLocalDate(doc, "lastProcessedDate"));
        Boolean active = doc.getBoolean("active");
        rule.setActive(active != null ? active : true);
        rule.setCreatedAt(BsonUtil.getInstant(doc, "createdAt"));
        return rule;
    }
}
