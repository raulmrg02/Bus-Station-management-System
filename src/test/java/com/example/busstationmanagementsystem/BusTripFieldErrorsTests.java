package com.example.busstationmanagementsystem;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.AfterEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.context.ActiveProfiles;
import com.example.busstationmanagementsystem.model.*;
import com.example.busstationmanagementsystem.service.*;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("memory")
class BusTripFieldErrorsTests {
    @LocalServerPort
    private int port;

    @Autowired
    private BusService busService;
    @Autowired
    private BusStationService stationService;
    @Autowired
    private RouteService routeService;
    @Autowired
    private BusTripService tripService;

    private final HttpClient httpClient = HttpClient.newHttpClient();

    @BeforeEach
    void setUpTripForValidation() {
        busService.registerBus(new Bus("FIELD-ERROR-BUS", "FIELD-ERROR-REG", 40,
                BusStatus.ACTIVE, "Field Error Coach", 2022));
        stationService.registerStation(new BusStation("FIELD-ERROR-STATION-A", "Field Error Origin", "Error City A"));
        stationService.registerStation(new BusStation("FIELD-ERROR-STATION-B", "Field Error Destination", "Error City B"));
        routeService.createRoute(new Route("FIELD-ERROR-ROUTE",
                stationService.getStationById("FIELD-ERROR-STATION-A"),
                stationService.getStationById("FIELD-ERROR-STATION-B"), java.math.BigDecimal.valueOf(10)));
        tripService.scheduleTrip(new BusTrip("FIELD-ERROR-EXISTING-TRIP", "FIELD-ERROR-ROUTE", "FIELD-ERROR-BUS",
                LocalDateTime.of(2027, 1, 1, 8, 0), LocalDateTime.of(2027, 1, 1, 10, 0), TripStatus.PLANNED));
    }

    @AfterEach
    void cleanUpTripForValidation() {
        tripService.deleteTrip("FIELD-ERROR-EXISTING-TRIP");
        routeService.deleteRoute("FIELD-ERROR-ROUTE");
        stationService.deleteById("FIELD-ERROR-STATION-A");
        stationService.deleteById("FIELD-ERROR-STATION-B");
        busService.deleteById("FIELD-ERROR-BUS");
    }

    @Test
    void showsBusinessRuleErrorsUnderTheirFields() throws Exception {
        assertTripError("UNKNOWN-ROUTE", "FIELD-ERROR-BUS", "2027-01-20T08:00", "2027-01-20T10:00",
                "Assigned route does not exist", "routeId");
        assertTripError("FIELD-ERROR-ROUTE", "UNKNOWN-BUS", "2027-01-20T08:00", "2027-01-20T10:00",
                "Assigned bus does not exist", "busId");
        assertTripError("FIELD-ERROR-ROUTE", "FIELD-ERROR-BUS", "2027-01-01T08:00", "2027-01-01T10:00",
                "overlapping trip", "busId");
        assertTripError("FIELD-ERROR-ROUTE", "FIELD-ERROR-BUS", "2027-01-20T10:00", "2027-01-20T08:00",
                "Arrival time must be after start time", "arrivalTime");
    }

    @Test
    void editFormKeepsExistingStartAndArrivalDateTimes() throws Exception {
        HttpResponse<String> response = httpClient.send(
                HttpRequest.newBuilder(URI.create(
                                "http://localhost:" + port + "/trips/FIELD-ERROR-EXISTING-TRIP/edit"))
                        .GET()
                        .build(),
                HttpResponse.BodyHandlers.ofString());

        assertEquals(200, response.statusCode());
        assertTrue(response.body().contains("name=\"startTime\" value=\"2027-01-01T08:00:00\""),
                response.body());
        assertTrue(response.body().contains("name=\"arrivalTime\" value=\"2027-01-01T10:00:00\""),
                response.body());
    }

    private void assertTripError(String routeId, String busId, String startTime, String arrivalTime,
                                 String message, String field) throws Exception {
        String body = "id=INVALID-TRIP&routeId=" + routeId + "&busId=" + busId
                + "&startTime=" + startTime + "&arrivalTime=" + arrivalTime + "&status=PLANNED";
        HttpResponse<String> response = httpClient.send(
                HttpRequest.newBuilder(URI.create("http://localhost:" + port + "/trips"))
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

}
