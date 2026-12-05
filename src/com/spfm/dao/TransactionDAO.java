package com.spfm.dao;

import com.mongodb.client.MongoCollection;
import com.mongodb.client.model.Accumulators;
import com.mongodb.client.model.Aggregates;
import com.mongodb.client.model.Filters;
import com.mongodb.client.model.Indexes;
import com.mongodb.client.model.Sorts;
import com.mongodb.client.model.Updates;
import com.mongodb.client.result.DeleteResult;
import com.mongodb.client.result.UpdateResult;
import com.spfm.config.MongoConfig;
import com.spfm.model.Transaction;
import org.bson.Document;
import org.bson.conversions.Bson;
import org.bson.types.ObjectId;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * MongoDB persistence and aggregation operations for Transaction documents.
 */
public class TransactionDAO {

    private static final String COLLECTION = "transactions";
    private final MongoCollection<Document> collection;

    public TransactionDAO() {
        this.collection = MongoConfig.getCollection(COLLECTION);
        collection.createIndex(Indexes.compoundIndex(
                Indexes.ascending("userId"),
                Indexes.descending("transactionDate")
        ));
        collection.createIndex(Indexes.compoundIndex(
                Indexes.ascending("userId"),
                Indexes.ascending("category")
        ));
    }

    public Transaction create(Transaction tx) {
        if (tx.getId() == null) {
            tx.setId(new ObjectId());
        }
        if (tx.getCreatedAt() == null) {
            tx.setCreatedAt(Instant.now());
        }
        collection.insertOne(toDocument(tx));
        return tx;
    }

    public Optional<Transaction> findByIdAndUserId(ObjectId txId, ObjectId userId) {
        Document doc = collection.find(Filters.and(
                Filters.eq("_id", txId),
                Filters.eq("userId", userId)
        )).first();
        return Optional.ofNullable(doc).map(this::fromDocument);
    }

    public List<Transaction> findByUserId(ObjectId userId, int limit) {
        List<Transaction> results = new ArrayList<>();
        var iterable = collection.find(Filters.eq("userId", userId))
                .sort(Sorts.orderBy(Sorts.descending("transactionDate"), Sorts.descending("createdAt")));
        if (limit > 0) {
            iterable = iterable.limit(limit);
        }
        for (Document doc : iterable) {
            results.add(fromDocument(doc));
        }
        return results;
    }

    public List<Transaction> findFiltered(ObjectId userId,
                                          Transaction.TransactionType type,
                                          String category,
                                          LocalDate startDate,
                                          LocalDate endDate) {
        List<Bson> filters = new ArrayList<>();
        filters.add(Filters.eq("userId", userId));
        if (type != null) {
            filters.add(Filters.eq("type", type.name()));
        }
        if (category != null && !category.isBlank()) {
            filters.add(Filters.eq("category", category.trim()));
        }
        if (startDate != null) {
            filters.add(Filters.gte("transactionDate", BsonUtil.toDate(startDate)));
        }
        if (endDate != null) {
            filters.add(Filters.lte("transactionDate", BsonUtil.toDate(endDate)));
        }

        List<Transaction> results = new ArrayList<>();
        for (Document doc : collection.find(Filters.and(filters))
                .sort(Sorts.orderBy(Sorts.descending("transactionDate"), Sorts.descending("createdAt")))) {
            results.add(fromDocument(doc));
        }
        return results;
    }

    public boolean update(Transaction tx) {
        UpdateResult res = collection.updateOne(
                Filters.and(Filters.eq("_id", tx.getId()), Filters.eq("userId", tx.getUserId())),
                Updates.combine(
                        Updates.set("accountId", tx.getAccountId()),
                        Updates.set("type", tx.getType().name()),
                        Updates.set("category", tx.getCategory()),
                        Updates.set("amount", BsonUtil.toDecimal128(tx.getAmount())),
                        Updates.set("description", tx.getDescription()),
                        Updates.set("transactionDate", BsonUtil.toDate(tx.getTransactionDate()))
                )
        );
        return res.getMatchedCount() > 0;
    }

    public boolean deleteByIdAndUserId(ObjectId txId, ObjectId userId) {
        DeleteResult res = collection.deleteOne(Filters.and(
                Filters.eq("_id", txId),
                Filters.eq("userId", userId)
        ));
        return res.getDeletedCount() > 0;
    }

    public long countByAccountId(ObjectId accountId, ObjectId userId) {
        return collection.countDocuments(Filters.and(
                Filters.eq("userId", userId),
                Filters.eq("accountId", accountId)
        ));
    }

    /**
     * Aggregates total amount by transaction type for a specific month using MongoDB aggregation.
     */
    public BigDecimal sumByTypeForMonth(ObjectId userId, Transaction.TransactionType type, YearMonth month) {
        LocalDate start = month.atDay(1);
        LocalDate end = month.atEndOfMonth();

        Document result = collection.aggregate(Arrays.asList(
                Aggregates.match(Filters.and(
                        Filters.eq("userId", userId),
                        Filters.eq("type", type.name()),
                        Filters.gte("transactionDate", BsonUtil.toDate(start)),
                        Filters.lte("transactionDate", BsonUtil.toDate(end))
                )),
                Aggregates.group(null, Accumulators.sum("total", "$amount"))
        )).first();

        return result != null ? BsonUtil.getBigDecimal(result, "total") : BigDecimal.ZERO.setScale(2);
    }

    /**
     * Aggregates expense amounts grouped by category for a specific month, sorted highest first.
     */
    public Map<String, BigDecimal> sumExpenseByCategoryForMonth(ObjectId userId, YearMonth month) {
        LocalDate start = month.atDay(1);
        LocalDate end = month.atEndOfMonth();

        Map<String, BigDecimal> breakdown = new LinkedHashMap<>();
        for (Document doc : collection.aggregate(Arrays.asList(
                Aggregates.match(Filters.and(
                        Filters.eq("userId", userId),
                        Filters.eq("type", Transaction.TransactionType.EXPENSE.name()),
                        Filters.gte("transactionDate", BsonUtil.toDate(start)),
                        Filters.lte("transactionDate", BsonUtil.toDate(end))
                )),
                Aggregates.group("$category", Accumulators.sum("total", "$amount")),
                Aggregates.sort(Sorts.descending("total"))
        ))) {
            String category = doc.getString("_id");
            breakdown.put(category != null ? category : "Uncategorized", BsonUtil.getBigDecimal(doc, "total"));
        }
        return breakdown;
    }

    /**
     * Computes actual expense for one specific category in a given month.
     */
    public BigDecimal sumExpenseForCategoryAndMonth(ObjectId userId, String category, YearMonth month) {
        LocalDate start = month.atDay(1);
        LocalDate end = month.atEndOfMonth();

        Document result = collection.aggregate(Arrays.asList(
                Aggregates.match(Filters.and(
                        Filters.eq("userId", userId),
                        Filters.eq("type", Transaction.TransactionType.EXPENSE.name()),
                        Filters.eq("category", category),
                        Filters.gte("transactionDate", BsonUtil.toDate(start)),
                        Filters.lte("transactionDate", BsonUtil.toDate(end))
                )),
                Aggregates.group(null, Accumulators.sum("total", "$amount"))
        )).first();

        return result != null ? BsonUtil.getBigDecimal(result, "total") : BigDecimal.ZERO.setScale(2);
    }

    private Document toDocument(Transaction tx) {
        return new Document("_id", tx.getId())
                .append("userId", tx.getUserId())
                .append("accountId", tx.getAccountId())
                .append("type", tx.getType().name())
                .append("category", tx.getCategory())
                .append("amount", BsonUtil.toDecimal128(tx.getAmount()))
                .append("description", tx.getDescription())
                .append("transactionDate", BsonUtil.toDate(tx.getTransactionDate()))
                .append("createdAt", BsonUtil.toDate(tx.getCreatedAt()));
    }

    private Transaction fromDocument(Document doc) {
        Transaction tx = new Transaction();
        tx.setId(doc.getObjectId("_id"));
        tx.setUserId(doc.getObjectId("userId"));
        tx.setAccountId(doc.getObjectId("accountId"));
        tx.setType(BsonUtil.getEnum(doc, "type", Transaction.TransactionType.class, Transaction.TransactionType.EXPENSE));
        tx.setCategory(doc.getString("category"));
        tx.setAmount(BsonUtil.getBigDecimal(doc, "amount"));
        tx.setDescription(doc.getString("description"));
        tx.setTransactionDate(BsonUtil.getLocalDate(doc, "transactionDate"));
        tx.setCreatedAt(BsonUtil.getInstant(doc, "createdAt"));
        return tx;
    }
}
