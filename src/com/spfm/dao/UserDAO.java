package com.spfm.dao;

import com.mongodb.client.MongoCollection;
import com.mongodb.client.model.Filters;
import com.mongodb.client.model.IndexOptions;
import com.mongodb.client.model.Indexes;
import com.mongodb.client.model.Updates;
import com.mongodb.client.result.UpdateResult;
import com.spfm.config.MongoConfig;
import com.spfm.model.User;
import org.bson.Document;
import org.bson.types.ObjectId;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Optional;

/**
 * MongoDB persistence operations for User documents.
 */
public class UserDAO {

    private static final String COLLECTION = "users";
    private final MongoCollection<Document> collection;

    public UserDAO() {
        this.collection = MongoConfig.getCollection(COLLECTION);
        ensureIndexes();
    }

    private void ensureIndexes() {
        collection.createIndex(Indexes.ascending("usernameLower"), new IndexOptions().unique(true));
        collection.createIndex(Indexes.ascending("emailLower"), new IndexOptions().unique(true));
    }

    public User create(User user) {
        if (user.getId() == null) {
            user.setId(new ObjectId());
        }
        Instant now = Instant.now();
        user.setCreatedAt(now);
        user.setUpdatedAt(now);
        collection.insertOne(toDocument(user));
        return user;
    }

    public Optional<User> findById(ObjectId id) {
        Document doc = collection.find(Filters.eq("_id", id)).first();
        return Optional.ofNullable(doc).map(this::fromDocument);
    }

    public Optional<User> findByUsername(String username) {
        if (username == null) {
            return Optional.empty();
        }
        Document doc = collection.find(Filters.eq("usernameLower", username.trim().toLowerCase())).first();
        return Optional.ofNullable(doc).map(this::fromDocument);
    }

    public Optional<User> findByEmail(String email) {
        if (email == null) {
            return Optional.empty();
        }
        Document doc = collection.find(Filters.eq("emailLower", email.trim().toLowerCase())).first();
        return Optional.ofNullable(doc).map(this::fromDocument);
    }

    public Optional<User> findByUsernameOrEmail(String identifier) {
        if (identifier == null || identifier.isBlank()) {
            return Optional.empty();
        }
        String normalized = identifier.trim().toLowerCase();
        Document doc = collection.find(Filters.or(
                Filters.eq("usernameLower", normalized),
                Filters.eq("emailLower", normalized)
        )).first();
        return Optional.ofNullable(doc).map(this::fromDocument);
    }

    public boolean updateProfile(ObjectId userId, String fullName, String currency, BigDecimal monthlyIncomeTarget) {
        UpdateResult res = collection.updateOne(
                Filters.eq("_id", userId),
                Updates.combine(
                        Updates.set("fullName", fullName),
                        Updates.set("currency", currency.toUpperCase()),
                        Updates.set("monthlyIncomeTarget", BsonUtil.toDecimal128(monthlyIncomeTarget)),
                        Updates.set("updatedAt", BsonUtil.toDate(Instant.now()))
                )
        );
        return res.getModifiedCount() > 0 || res.getMatchedCount() > 0;
    }

    public boolean updatePasswordHash(ObjectId userId, String newPasswordHash) {
        UpdateResult res = collection.updateOne(
                Filters.eq("_id", userId),
                Updates.combine(
                        Updates.set("passwordHash", newPasswordHash),
                        Updates.set("updatedAt", BsonUtil.toDate(Instant.now()))
                )
        );
        return res.getModifiedCount() > 0;
    }

    private Document toDocument(User user) {
        return new Document("_id", user.getId())
                .append("username", user.getUsername())
                .append("usernameLower", user.getUsername().trim().toLowerCase())
                .append("email", user.getEmail())
                .append("emailLower", user.getEmail().trim().toLowerCase())
                .append("fullName", user.getFullName())
                .append("passwordHash", user.getPasswordHash())
                .append("currency", user.getCurrency())
                .append("monthlyIncomeTarget", BsonUtil.toDecimal128(user.getMonthlyIncomeTarget()))
                .append("createdAt", BsonUtil.toDate(user.getCreatedAt()))
                .append("updatedAt", BsonUtil.toDate(user.getUpdatedAt()));
    }

    private User fromDocument(Document doc) {
        User user = new User();
        user.setId(doc.getObjectId("_id"));
        user.setUsername(doc.getString("username"));
        user.setEmail(doc.getString("email"));
        user.setFullName(doc.getString("fullName"));
        user.setPasswordHash(doc.getString("passwordHash"));
        user.setCurrency(doc.getString("currency"));
        user.setMonthlyIncomeTarget(BsonUtil.getBigDecimal(doc, "monthlyIncomeTarget"));
        user.setCreatedAt(BsonUtil.getInstant(doc, "createdAt"));
        user.setUpdatedAt(BsonUtil.getInstant(doc, "updatedAt"));
        return user;
    }
}
