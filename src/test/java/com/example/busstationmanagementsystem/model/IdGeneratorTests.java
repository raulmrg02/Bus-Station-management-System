package com.example.busstationmanagementsystem.model;

import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class IdGeneratorTests {
    @Test
    void generatesSequentialIdsWithSeparateEntityPrefixes() {
        assertEquals("TEST-1", IdGenerator.generate("TEST"));
        assertEquals("TEST-2", IdGenerator.generate("TEST"));

        Set<String> routeIds = new HashSet<>();
        Set<String> stationIds = new HashSet<>();
        Set<String> tripIds = new HashSet<>();

        for (int i = 0; i < 1_000; i++) {
            routeIds.add(new Route().getId());
            stationIds.add(new BusStation().getId());
            tripIds.add(new BusTrip().getId());
        }

        assertEquals(1_000, routeIds.size());
        assertEquals(1_000, stationIds.size());
        assertEquals(1_000, tripIds.size());
        assertTrue(routeIds.stream().allMatch(id -> id.matches("RT-\\d+")));
        assertTrue(stationIds.stream().allMatch(id -> id.matches("ST-\\d+")));
        assertTrue(tripIds.stream().allMatch(id -> id.matches("TR-\\d+")));
    }
}
