package com.spfm.dao;

import com.mongodb.client.MongoCollection;
import com.mongodb.client.model.Filters;
import com.mongodb.client.model.Indexes;
import com.mongodb.client.model.Sorts;
import com.mongodb.client.model.Updates;
import com.mongodb.client.result.DeleteResult;
import com.mongodb.client.result.UpdateResult;
import com.spfm.config.MongoConfig;
import com.spfm.model.Account;
import org.bson.Document;
import org.bson.types.ObjectId;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * MongoDB persistence operations for Account documents.
 */
public class AccountDAO {

    private static final String COLLECTION = "accounts";
    private final MongoCollection<Document> collection;

    public AccountDAO() {
        this.collection = MongoConfig.getCollection(COLLECTION);
        collection.createIndex(Indexes.ascending("userId", "accountName"));
    }

    public Account create(Account account) {
        if (account.getId() == null) {
            account.setId(new ObjectId());
        }
        Instant now = Instant.now();
        account.setCreatedAt(now);
        account.setUpdatedAt(now);
        collection.insertOne(toDocument(account));
        return account;
    }

    public Optional<Account> findByIdAndUserId(ObjectId accountId, ObjectId userId) {
        Document doc = collection.find(Filters.and(
                Filters.eq("_id", accountId),
                Filters.eq("userId", userId)
        )).first();
        return Optional.ofNullable(doc).map(this::fromDocument);
    }

    public List<Account> findByUserId(ObjectId userId) {
        List<Account> results = new ArrayList<>();
        for (Document doc : collection.find(Filters.eq("userId", userId))
                .sort(Sorts.ascending("accountName"))) {
            results.add(fromDocument(doc));
        }
        return results;
    }

    public boolean updateDetails(ObjectId accountId, ObjectId userId, String accountName,
                                 Account.AccountType accountType, String institution) {
        UpdateResult res = collection.updateOne(
                Filters.and(Filters.eq("_id", accountId), Filters.eq("userId", userId)),
                Updates.combine(
                        Updates.set("accountName", accountName),
                        Updates.set("accountType", accountType.name()),
                        Updates.set("institution", institution),
                        Updates.set("updatedAt", BsonUtil.toDate(Instant.now()))
                )
        );
        return res.getMatchedCount() > 0;
    }

    /**
     * Atomically adjusts an account's balance by delta (positive or negative).
     */
    public boolean adjustBalance(ObjectId accountId, ObjectId userId, BigDecimal delta) {
        UpdateResult res = collection.updateOne(
                Filters.and(Filters.eq("_id", accountId), Filters.eq("userId", userId)),
                Updates.combine(
                        Updates.inc("balance", BsonUtil.toDecimal128(delta)),
                        Updates.set("updatedAt", BsonUtil.toDate(Instant.now()))
                )
        );
        return res.getMatchedCount() > 0;
    }

    public boolean deleteByIdAndUserId(ObjectId accountId, ObjectId userId) {
        DeleteResult res = collection.deleteOne(Filters.and(
                Filters.eq("_id", accountId),
                Filters.eq("userId", userId)
        ));
        return res.getDeletedCount() > 0;
    }

    private Document toDocument(Account account) {
        return new Document("_id", account.getId())
                .append("userId", account.getUserId())
                .append("accountName", account.getAccountName())
                .append("accountType", account.getAccountType().name())
                .append("institution", account.getInstitution())
                .append("balance", BsonUtil.toDecimal128(account.getBalance()))
                .append("createdAt", BsonUtil.toDate(account.getCreatedAt()))
                .append("updatedAt", BsonUtil.toDate(account.getUpdatedAt()));
    }

    private Account fromDocument(Document doc) {
        Account account = new Account();
        account.setId(doc.getObjectId("_id"));
        account.setUserId(doc.getObjectId("userId"));
        account.setAccountName(doc.getString("accountName"));
        account.setAccountType(BsonUtil.getEnum(doc, "accountType", Account.AccountType.class, Account.AccountType.BANK));
        account.setInstitution(doc.getString("institution"));
        account.setBalance(BsonUtil.getBigDecimal(doc, "balance"));
        account.setCreatedAt(BsonUtil.getInstant(doc, "createdAt"));
        account.setUpdatedAt(BsonUtil.getInstant(doc, "updatedAt"));
        return account;
    }
}
