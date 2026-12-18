package com.antony.orders.infra.persistence.utils;

import java.math.BigDecimal;

public final class Validation {

    private Validation() {
    }

    public static <T> T requireNotNull(T value, String field) {
        if (value == null) {
            throw new IllegalArgumentException(field + " must not be null");
        }
        return value;
    }

    public static String requireNotBlank(String value, String field) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(field + " must not be null or empty");
        }
        return value;
    }

    public static BigDecimal requireNonNegative(BigDecimal value, String field) {
        requireNotNull(value, field);
        if (value.signum() < 0) {
            throw new IllegalArgumentException(field + " must not be negative");
        }
        return value;
    }

    public static Integer requireNonNegative(Integer value, String field) {
        requireNotNull(value, field);
        if (value < 0) {
            throw new IllegalArgumentException(field + " must not be negative");
        }
        return value;
    }

    public static int requirePositive(int value, String field) {
        if (value <= 0) {
            throw new IllegalArgumentException(field + " must be greater than zero");
        }
        return value;
    }
}


