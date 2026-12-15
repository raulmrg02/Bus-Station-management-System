package com.example.busstationmanagementsystem;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.web.server.LocalServerPort;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

abstract class AbstractCrudWorkflowTests {
    private static final String STATION_A = "CRUD-STATION-A";
    private static final String STATION_B = "CRUD-STATION-B";
    private static final String BUS = "CRUD-BUS";
    private static final String ROUTE = "CRUD-ROUTE";
    private static final String TRIP = "CRUD-TRIP";
    private static final String PASSENGER = "CRUD-PASSENGER";
    private static final String STAFF = "CRUD-STAFF";
    private static final String ASSIGNMENT = "CRUD-ASSIGNMENT";
    private static final String TICKET = "CRUD-TICKET";

    @LocalServerPort
    private int port;

    private final HttpClient httpClient = HttpClient.newHttpClient();

    @Test
    void exercisesCreateEditDetailsAndDeleteForEveryEntity() throws Exception {
        List<String> endpoints = List.of("buses", "stations", "routes", "trips", "passengers",
                "staff", "duty-assignments", "tickets");
        for (String endpoint : endpoints) {
            HttpResponse<String> index = get("/" + endpoint);
            assertEquals(200, index.statusCode(), endpoint);
            assertFalse(index.body().contains("repository="), endpoint);
            assertEquals(200, get("/" + endpoint + "/new").statusCode(), endpoint + " create form");
        }

        String passengerForm = get("/passengers/new").body();
        assertTrue(passengerForm.contains("<select id=\"currency\""), passengerForm);
        assertTrue(passengerForm.contains("value=\"RON\""), passengerForm);
        assertTrue(passengerForm.contains("value=\"EUR\""), passengerForm);
        assertTrue(passengerForm.contains("value=\"USD\""), passengerForm);

        assertRedirect(post("/stations", fields(
                "id", STATION_A, "name", "CRUD Station A", "city", "Oldtown")));
        assertRedirect(post("/stations", fields(
                "id", STATION_B, "name", "CRUD Station B", "city", "Newtown")));
        assertEquals(200, get("/stations/" + STATION_A + "/edit").statusCode());

        assertRedirect(post("/routes", fields(
                "id", ROUTE, "originId", STATION_A, "destinationId", STATION_B, "distance", "12.5")));
        assertRedirect(post("/buses", fields(
                "id", BUS, "registrationNumber", "CRUD-REG", "capacity", "8", "model", "Initial Model",
                "manufactureYear", "2022", "status", "ACTIVE")));
        assertRedirect(post("/passengers", fields(
                "id", PASSENGER, "name", "Initial Passenger", "currency", "EUR",
                "email", "crud-passenger@example.test")));
        assertRedirect(post("/staff", fields(
                "id", STAFF, "name", "Initial Driver", "staffType", "DRIVER",
                "yearsOfExperience", "4", "employeeCode", "")));
        assertEquals(200, get("/routes/" + ROUTE + "/edit").statusCode());
        assertEquals(200, get("/buses/" + BUS + "/edit").statusCode());
        assertEquals(200, get("/passengers/" + PASSENGER + "/edit").statusCode());
        assertEquals(200, get("/staff/" + STAFF + "/edit").statusCode());

        assertRedirect(post("/trips", fields(
                "id", TRIP, "routeId", ROUTE, "busId", BUS, "startTime", "2027-01-15T08:30",
                "arrivalTime", "2027-01-15T10:00", "status", "PLANNED")));
        String tripForm = get("/trips/new").body();
        assertTrue(tripForm.contains("<select id=\"routeId\""), tripForm);
        assertTrue(tripForm.contains("value=\"" + ROUTE + "\""), tripForm);
        assertTrue(tripForm.contains("<select id=\"busId\""), tripForm);
        assertTrue(tripForm.contains("value=\"" + BUS + "\""), tripForm);
        assertRedirect(post("/duty-assignments", fields(
                "id", ASSIGNMENT, "tripId", TRIP, "staffId", STAFF, "role", "PRIMARY_DRIVER")));
        String assignmentForm = get("/duty-assignments/new").body();
        assertTrue(assignmentForm.contains("<select id=\"tripId\""), assignmentForm);
        assertTrue(assignmentForm.contains("value=\"" + TRIP + "\""), assignmentForm);
        assertTrue(assignmentForm.contains("<select id=\"staffId\""), assignmentForm);
        assertTrue(assignmentForm.contains("value=\"" + STAFF + "\""), assignmentForm);
        assertRedirect(post("/tickets", fields(
                "id", TICKET, "tripId", TRIP, "passengerId", PASSENGER,
                "seatNumber", "01A", "price", "25.00")));

        assertEquals(200, get("/trips/" + TRIP + "/edit").statusCode());
        assertEquals(200, get("/duty-assignments/" + ASSIGNMENT + "/edit").statusCode());
        assertEquals(200, get("/tickets/" + TICKET + "/edit").statusCode());

        assertRedirect(post("/stations/" + STATION_A,
                fields("id", STATION_A, "name", "Updated Station A", "city", "Updatedtown")));
        assertRedirect(post("/buses/" + BUS, fields(
                "id", BUS, "registrationNumber", "CRUD-REG-UPDATED", "capacity", "9", "model", "Updated Model",
                "manufactureYear", "2023", "status", "ACTIVE")));
        assertRedirect(post("/passengers/" + PASSENGER, fields(
                "id", PASSENGER, "name", "Updated Passenger", "currency", "USD",
                "email", "crud-passenger-updated@example.test")));
        assertRedirect(post("/staff/" + STAFF, fields(
                "id", STAFF, "name", "Updated Manager", "staffType", "MANAGER",
                "yearsOfExperience", "0", "employeeCode", "CRUD-MGR")));
        assertRedirect(post("/routes/" + ROUTE, fields(
                "originId", STATION_A, "destinationId", STATION_B, "distance", "19.75")));
        assertRedirect(post("/tickets/" + TICKET, fields(
                "id", TICKET, "tripId", TRIP, "passengerId", PASSENGER,
                "seatNumber", "02A", "price", "30.50")));
        assertRedirect(post("/duty-assignments/" + ASSIGNMENT, fields(
                "id", ASSIGNMENT, "tripId", TRIP, "staffId", STAFF, "role", "")));
        assertRedirect(post("/trips/" + TRIP, fields(
                "id", TRIP, "routeId", ROUTE, "busId", BUS, "startTime", "2027-01-15T09:00",
                "arrivalTime", "2027-01-15T10:30", "status", "PLANNED")));

        assertDetailContains("/stations/" + STATION_A, "Updated Station A");
        assertDetailContains("/buses/" + BUS, "Updated Model");
        assertDetailContains("/routes/" + ROUTE, "Updated Station A");
        assertDetailContains("/trips/" + TRIP, TICKET);
        assertDetailContains("/trips/" + TRIP, ASSIGNMENT);
        assertDetailContains("/passengers/" + PASSENGER, "Updated Passenger");
        assertDetailContains("/staff/" + STAFF, "CRUD-MGR");
        assertDetailContains("/duty-assignments/" + ASSIGNMENT, "Role");
        assertDetailContains("/tickets/" + TICKET, "02A");

        verifyPersistedState();

        assertRedirect(post("/tickets/" + TICKET + "/delete", Map.of()));
        assertRedirect(post("/duty-assignments/" + ASSIGNMENT + "/delete", Map.of()));
        assertRedirect(post("/trips/" + TRIP + "/delete", Map.of()));
        assertRedirect(post("/routes/" + ROUTE + "/delete", Map.of()));
        assertRedirect(post("/stations/" + STATION_A + "/delete", Map.of()));
        assertRedirect(post("/stations/" + STATION_B + "/delete", Map.of()));
        assertRedirect(post("/buses/" + BUS + "/delete", Map.of()));
        assertRedirect(post("/passengers/" + PASSENGER + "/delete", Map.of()));
        assertRedirect(post("/staff/" + STAFF + "/delete", Map.of()));

        for (String endpoint : endpoints) {
            assertEquals(200, get("/" + endpoint).statusCode(), endpoint);
        }
        assertFalse(get("/stations").body().contains(STATION_A));
        assertFalse(get("/buses").body().contains(BUS));
        assertFalse(get("/routes").body().contains(ROUTE));
        assertFalse(get("/trips").body().contains(TRIP));
        assertFalse(get("/passengers").body().contains(PASSENGER));
        assertFalse(get("/staff").body().contains(STAFF));
        assertFalse(get("/duty-assignments").body().contains(ASSIGNMENT));
        assertFalse(get("/tickets").body().contains(TICKET));
    }

    protected void verifyPersistedState() throws Exception {
    }


    private void assertDetailContains(String path, String value) throws Exception {
        HttpResponse<String> response = get(path);
        assertEquals(200, response.statusCode(), path);
        assertTrue(response.body().contains(value), path + " should show " + value);
    }

    private HttpResponse<String> get(String path) throws Exception {
        return httpClient.send(HttpRequest.newBuilder(URI.create(url(path))).GET().build(),
                HttpResponse.BodyHandlers.ofString());
    }

    private HttpResponse<String> post(String path, Map<String, String> fields) throws Exception {
        String body = fields.entrySet().stream()
                .map(entry -> encode(entry.getKey()) + "=" + encode(entry.getValue()))
                .collect(Collectors.joining("&"));
        HttpRequest request = HttpRequest.newBuilder(URI.create(url(path)))
                .header("Content-Type", "application/x-www-form-urlencoded")
                .POST(HttpRequest.BodyPublishers.ofString(body))
                .build();
        return httpClient.send(request, HttpResponse.BodyHandlers.ofString());
    }

    private String url(String path) {
        return "http://localhost:" + port + path;
    }

    private String encode(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8);
    }

    private Map<String, String> fields(String... pairs) {
        Map<String, String> fields = new LinkedHashMap<>();
        for (int index = 0; index < pairs.length; index += 2) {
            fields.put(pairs[index], pairs[index + 1]);
        }
        return fields;
    }

    private void assertRedirect(HttpResponse<String> response) {
        assertTrue(response.statusCode() >= 300 && response.statusCode() < 400,
                "Expected redirect, received " + response.statusCode() + ": " + response.body());
    }
}