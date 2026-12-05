package com.spfm.config;

import com.mongodb.ConnectionString;
import com.mongodb.MongoClientSettings;
import com.mongodb.client.MongoClient;
import com.mongodb.client.MongoClients;
import com.mongodb.client.MongoCollection;
import com.mongodb.client.MongoDatabase;
import org.bson.Document;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;
import java.util.concurrent.TimeUnit;

/**
 * Manages the MongoDB Sync Driver client lifecycle and database configuration.
 */
public final class MongoConfig {

    private static final String DEFAULT_URI = "mongodb://localhost:27017";
    private static final String DEFAULT_DB = "smart_personal_finance_manager";
    private static final int DEFAULT_TIMEOUT_MS = 5000;

    private static MongoClient mongoClient;
    private static MongoDatabase database;
    private static String connectionUri;
    private static String databaseName;

    private MongoConfig() {
    }

    /**
     * Initializes the singleton MongoClient and selects the configured database.
     */
    public static synchronized void initialize() {
        if (mongoClient != null) {
            return;
        }

        Properties props = loadProperties();

        String envUri = System.getenv("MONGODB_URI");
        String envDb = System.getenv("MONGODB_DB");

        connectionUri = (envUri != null && !envUri.isBlank())
                ? envUri.trim()
                : props.getProperty("mongodb.uri", DEFAULT_URI).trim();

        databaseName = (envDb != null && !envDb.isBlank())
                ? envDb.trim()
                : props.getProperty("mongodb.database", DEFAULT_DB).trim();

        int connectTimeoutMs = parseIntOrDefault(props.getProperty("mongodb.connectTimeoutMs"), DEFAULT_TIMEOUT_MS);
        int serverSelectionTimeoutMs = parseIntOrDefault(
                props.getProperty("mongodb.serverSelectionTimeoutMs"), DEFAULT_TIMEOUT_MS);

        MongoClientSettings settings = MongoClientSettings.builder()
                .applyConnectionString(new ConnectionString(connectionUri))
                .applyToSocketSettings(builder -> builder.connectTimeout(connectTimeoutMs, TimeUnit.MILLISECONDS))
                .applyToClusterSettings(
                        builder -> builder.serverSelectionTimeout(serverSelectionTimeoutMs, TimeUnit.MILLISECONDS))
                .build();

        mongoClient = MongoClients.create(settings);
        database = mongoClient.getDatabase(databaseName);
    }

    /**
     * Tests connectivity to MongoDB by executing a ping command.
     */
    public static boolean testConnection() {
        try {
            getDatabase().runCommand(new Document("ping", 1));
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    /**
     * Returns the active MongoDatabase instance, initializing if needed.
     */
    public static synchronized MongoDatabase getDatabase() {
        if (database == null) {
            initialize();
        }
        return database;
    }

    /**
     * Returns a Document collection from the configured database.
     */
    public static MongoCollection<Document> getCollection(String collectionName) {
        return getDatabase().getCollection(collectionName);
    }

    public static String getDatabaseName() {
        if (databaseName == null) {
            initialize();
        }
        return databaseName;
    }

    public static String getMaskedConnectionUri() {
        if (connectionUri == null) {
            initialize();
        }
        return connectionUri.replaceAll("://([^:@]+):([^@]+)@", "://$1:****@");
    }

    /**
     * Closes the MongoClient cleanly on application shutdown.
     */
    public static synchronized void close() {
        if (mongoClient != null) {
            mongoClient.close();
            mongoClient = null;
            database = null;
        }
    }

    private static Properties loadProperties() {
        Properties props = new Properties();
        Path configPath = Path.of("config", "app.properties");
        if (Files.exists(configPath)) {
            try (InputStream in = Files.newInputStream(configPath)) {
                props.load(in);
            } catch (IOException ignored) {
                // Fall back to defaults if properties cannot be read
            }
        }
        return props;
    }

    private static int parseIntOrDefault(String value, int defaultValue) {
        if (value == null || value.isBlank()) {
            return defaultValue;
        }
        try {
            return Integer.parseInt(value.trim());
        } catch (NumberFormatException e) {
            return defaultValue;
        }
    }
}
