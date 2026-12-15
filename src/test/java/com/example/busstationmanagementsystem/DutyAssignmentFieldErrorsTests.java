package com.example.busstationmanagementsystem;

import com.example.busstationmanagementsystem.model.BusTrip;
import com.example.busstationmanagementsystem.model.DutyAssignment;
import com.example.busstationmanagementsystem.service.BusTripService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.context.ActiveProfiles;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("memory")
class DutyAssignmentFieldErrorsTests {
    @LocalServerPort
    private int port;

    @Autowired
    private BusTripService busTripService;

    private final HttpClient httpClient = HttpClient.newHttpClient();

    @Test
    void showsDutyAssignmentBusinessErrorsUnderTheirFields() throws Exception {
        BusTrip seededTrip = busTripService.getAllTrips().stream()
                .filter(trip -> trip.getAssignments().stream().anyMatch(assignment -> assignment.getRole() != null))
                .findFirst().orElseThrow();
        DutyAssignment seededDriverAssignment = seededTrip.getAssignments().stream()
                .filter(assignment -> assignment.getRole() != null).findFirst().orElseThrow();

        assertAssignmentError("INVALID-DUTY-TRIP", "UNKNOWN-TRIP", seededDriverAssignment.getStaffId(),
                "Trip not found", "tripId");
        assertAssignmentError("INVALID-DUTY-STAFF", seededTrip.getId(), "UNKNOWN-STAFF",
                "Staff member not found", "staffId");
        assertAssignmentError("INVALID-DUTY-DUPLICATE", seededTrip.getId(), seededDriverAssignment.getStaffId(),
                "already assigned to trip", "staffId");
    }

    private void assertAssignmentError(String id, String tripId, String staffId,
                                       String message, String field) throws Exception {
        String body = Map.of("id", id, "tripId", tripId, "staffId", staffId, "role", "PRIMARY_DRIVER")
                .entrySet().stream()
                .map(entry -> encode(entry.getKey()) + "=" + encode(entry.getValue()))
                .collect(Collectors.joining("&"));
        HttpResponse<String> response = httpClient.send(
                HttpRequest.newBuilder(URI.create("http://localhost:" + port + "/duty-assignments"))
                        .header("Content-Type", "application/x-www-form-urlencoded")
                        .POST(HttpRequest.BodyPublishers.ofString(body))
                        .build(),
                HttpResponse.BodyHandlers.ofString());

        assertEquals(200, response.statusCode());
        assertTrue(response.body().contains(message), response.body());
        assertFalse(response.body().contains("errorMessage"), response.body());
        int fieldPosition = response.body().indexOf("id=\"" + field + "\"");
        int errorPosition = response.body().indexOf(message);
        assertTrue(fieldPosition >= 0 && errorPosition > fieldPosition,
                "Expected " + message + " under " + field + ": " + response.body());
    }

    private String encode(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8);
    }
}
