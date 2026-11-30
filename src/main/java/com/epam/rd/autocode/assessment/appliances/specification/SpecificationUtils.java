package com.epam.rd.autocode.assessment.appliances.specification;

import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.Expression;
import jakarta.persistence.criteria.Predicate;

import java.util.Locale;

/** Shared Criteria API helpers for safe, case-insensitive filtering. */
public final class SpecificationUtils {

    private SpecificationUtils() {
    }

    public static boolean hasText(String value) {
        return value != null && !value.isBlank();
    }

    public static Predicate containsIgnoreCase(CriteriaBuilder cb, Expression<String> expression, String value) {
        String escaped = value.trim().toLowerCase(Locale.ROOT)
                .replace("\\", "\\\\")
                .replace("%", "\\%")
                .replace("_", "\\_");
        return cb.like(cb.lower(expression), "%" + escaped + "%", '\\');
    }
}