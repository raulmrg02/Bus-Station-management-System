package com.example.busstationmanagementsystem.service;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.function.ToDoubleFunction;
import java.util.function.Function;

final class Filtering {
    private Filtering() {
    }

    static <T> List<T> filter(List<T> values, Map<String, String> filters,
                              Map<String, Function<T, String>> fields) {
        return values.stream()
                .filter(value -> fields.entrySet().stream().allMatch(field ->
                        matches(field.getValue().apply(value), filters.get(field.getKey()))))
                .toList();
    }

    static <T> List<T> numberRange(List<T> values, Map<String, String> filters,
                                   String field, ToDoubleFunction<T> valueExtractor) {
        String minimum = filters.get(field + "Min");
        String maximum = filters.get(field + "Max");
        if ((minimum == null || minimum.isBlank()) && (maximum == null || maximum.isBlank())) {
            return values;
        }
        BigDecimal min = parseNumber(minimum, field + " minimum");
        BigDecimal max = parseNumber(maximum, field + " maximum");
        return values.stream()
                .filter(value -> {
                    BigDecimal actual = BigDecimal.valueOf(valueExtractor.applyAsDouble(value));
                    return (min == null || actual.compareTo(min) >= 0)
                            && (max == null || actual.compareTo(max) <= 0);
                })
                .toList();
    }

    static <T> List<T> dateTimeRange(List<T> values, Map<String, String> filters,
                                     String field, Function<T, LocalDateTime> valueExtractor) {
        LocalDateTime from = parseDateTime(filters.get(field + "From"), field + " start");
        LocalDateTime to = parseDateTime(filters.get(field + "To"), field + " end");
        if (from == null && to == null) {
            return values;
        }
        return values.stream()
                .filter(value -> {
                    LocalDateTime actual = valueExtractor.apply(value);
                    return actual != null && (from == null || !actual.isBefore(from))
                            && (to == null || !actual.isAfter(to));
                })
                .toList();
    }

    private static BigDecimal parseNumber(String value, String label) {
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            return new BigDecimal(value);
        } catch (NumberFormatException exception) {
            throw new IllegalArgumentException("Invalid " + label + ": " + value, exception);
        }
    }

    private static LocalDateTime parseDateTime(String value, String label) {
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            return LocalDateTime.parse(value);
        } catch (RuntimeException exception) {
            throw new IllegalArgumentException("Invalid " + label + ": " + value, exception);
        }
    }

    private static boolean matches(String value, String filter) {
        return filter == null || filter.isBlank()
                || value != null && value.toLowerCase(Locale.ROOT).contains(filter.trim().toLowerCase(Locale.ROOT));
    }
}
