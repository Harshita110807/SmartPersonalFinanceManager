package com.spfm.dao;

import org.bson.Document;
import org.bson.types.Decimal128;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.Date;

/**
 * Shared BSON type conversion helpers for DAO implementations.
 */
final class BsonUtil {

    private BsonUtil() {
    }

    static Decimal128 toDecimal128(BigDecimal value) {
        BigDecimal safe = (value != null) ? value : BigDecimal.ZERO;
        return new Decimal128(safe.setScale(2, RoundingMode.HALF_UP));
    }

    static BigDecimal getBigDecimal(Document doc, String field) {
        Object raw = doc.get(field);
        if (raw == null) {
            return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        }
        if (raw instanceof Decimal128 d128) {
            return d128.bigDecimalValue().setScale(2, RoundingMode.HALF_UP);
        }
        if (raw instanceof Number num) {
            return BigDecimal.valueOf(num.doubleValue()).setScale(2, RoundingMode.HALF_UP);
        }
        if (raw instanceof String str && !str.isBlank()) {
            return new BigDecimal(str.trim()).setScale(2, RoundingMode.HALF_UP);
        }
        return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
    }

    static Date toDate(LocalDate localDate) {
        if (localDate == null) {
            return null;
        }
        return Date.from(localDate.atStartOfDay(ZoneOffset.UTC).toInstant());
    }

    static LocalDate getLocalDate(Document doc, String field) {
        Date date = doc.getDate(field);
        if (date == null) {
            return null;
        }
        return date.toInstant().atZone(ZoneOffset.UTC).toLocalDate();
    }

    static Date toDate(Instant instant) {
        return instant != null ? Date.from(instant) : new Date();
    }

    static Instant getInstant(Document doc, String field) {
        Date date = doc.getDate(field);
        return date != null ? date.toInstant() : Instant.now();
    }

    static <E extends Enum<E>> E getEnum(Document doc, String field, Class<E> enumType, E fallback) {
        String val = doc.getString(field);
        if (val == null || val.isBlank()) {
            return fallback;
        }
        try {
            return Enum.valueOf(enumType, val.trim());
        } catch (IllegalArgumentException e) {
            return fallback;
        }
    }
}
