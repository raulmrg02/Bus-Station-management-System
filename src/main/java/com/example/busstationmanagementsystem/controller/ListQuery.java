package com.example.busstationmanagementsystem.controller;

import java.util.LinkedHashMap;
import java.util.Map;

record ListQuery(String sort, String direction, Map<String, String> filters) {
    static ListQuery from(Map<String, String> parameters) {
        Map<String, String> filters = new LinkedHashMap<>(parameters);
        String sort = filters.remove("sort");
        String direction = filters.remove("direction");
        return new ListQuery(
                sort == null || sort.isBlank() ? "id" : sort,
                "desc".equalsIgnoreCase(direction) ? "desc" : "asc",
                Map.copyOf(filters));
    }
}
