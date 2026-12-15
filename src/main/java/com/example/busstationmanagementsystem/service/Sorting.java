package com.example.busstationmanagementsystem.service;

import java.util.Comparator;
import java.util.List;
import java.util.function.Function;

final class Sorting {
    private Sorting() {
    }

    static <T, U extends Comparable<? super U>> Comparator<T> comparing(Function<T, U> keyExtractor) {
        return Comparator.comparing(keyExtractor, Comparator.nullsLast(Comparator.naturalOrder()));
    }

    static <T> Comparator<T> comparingText(Function<T, String> keyExtractor) {
        return Comparator.comparing(keyExtractor, Comparator.nullsLast(String.CASE_INSENSITIVE_ORDER));
    }

    static <T> List<T> sort(List<T> values, Comparator<T> comparator, String direction) {
        Comparator<T> orderedComparator = "desc".equalsIgnoreCase(direction)
                ? comparator.reversed()
                : comparator;
        return values.stream().sorted(orderedComparator).toList();
    }
}
