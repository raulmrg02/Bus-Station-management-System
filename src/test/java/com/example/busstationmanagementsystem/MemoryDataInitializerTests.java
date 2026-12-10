package com.example.busstationmanagementsystem;

import com.example.busstationmanagementsystem.model.*;
import com.example.busstationmanagementsystem.repository.CrudRepository;
import com.example.busstationmanagementsystem.service.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.context.ActiveProfiles;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("memory")
class MemoryDataInitializerTests {
    @LocalServerPort
    private int port;

    @Autowired
    private BusService busService;

    @Autowired
    private BusStationService busStationService;

    @Autowired
    private RouteService routeService;

    @Autowired
    private BusTripService busTripService;

    @Autowired
    private PassengerService passengerService;

    @Autowired
    private StaffService staffService;

    @Autowired
    private DutyAssignmentService dutyAssignmentService;

    @Autowired
    private TicketService ticketService;

    @Autowired
    private CrudRepository<BusTrip, String> busTripRepository;

    @Test
    void initializesTenLinkedExamplesForEachModel() {
        assertEquals(10, busService.getAllBuses().size());
        assertEquals(10, busStationService.getAllStations().size());
        assertEquals(10, routeService.getAllRoutes().size());
        assertEquals(10, busTripService.getAllTrips().size());
        assertEquals(10, passengerService.getAllPassengers().size());
        assertEquals(10, staffService.getAllStaff().size());
        assertEquals(10, dutyAssignmentService.getAllAssignments().size());
        assertEquals(10, ticketService.getAllTickets().size());

        assertTrue(staffService.getAllDrivers().size() > 0);
        assertTrue(staffService.getAllTripManagers().size() > 0);
        assertEquals(1, busTripService.getTripById("MEM-TRIP-01").getTickets().size());
        assertEquals(1, busTripService.getTripById("MEM-TRIP-01").getAssignments().size());
        assertEquals(1, passengerService.getPassengerById("MEM-PASSENGER-01").getTickets().size());
        assertTrue(busStationService.getStationById("MEM-STATION-01").getTrips().size() > 0);
        assertTrue(routeService.getRouteById("MEM-ROUTE-01").getTrips().size() > 0);
    }

    @Test
    void rendersTheSeededRecordsInAllModelTables() throws Exception {
        HttpClient client = HttpClient.newHttpClient();
        List<String> endpoints = List.of("buses", "stations", "routes", "trips", "passengers",
                "staff", "duty-assignments", "tickets");

        for (String endpoint : endpoints) {
            HttpResponse<String> response = client.send(HttpRequest.newBuilder(
                            URI.create("http://localhost:" + port + "/" + endpoint)).GET().build(),
                    HttpResponse.BodyHandlers.ofString());
            assertEquals(200, response.statusCode(), endpoint);
            assertEquals(11, response.body().split("<tr>", -1).length - 1, endpoint);
            assertTrue(response.body().contains("MEM-"), endpoint);
        }
    }

    @Test
    void showsExistingDatesWhenEditingATrip() throws Exception {
        HttpResponse<String> response = HttpClient.newHttpClient().send(HttpRequest.newBuilder(
                        URI.create("http://localhost:" + port + "/trips/MEM-TRIP-01/edit")).GET().build(),
                HttpResponse.BodyHandlers.ofString());

        assertEquals(200, response.statusCode());
        assertTrue(response.body().contains("id=\"startTime\" name=\"startTime\" value=\"2027-01-01T08:00\""),
                "Start time should render in datetime-local format");
        assertTrue(response.body().contains("id=\"arrivalTime\" name=\"arrivalTime\" value=\"2027-01-01T10:00\""),
                "Arrival time should render in datetime-local format");
    }

    @Test
    void preservesTripDatesWhenAnUpdateOmitsThem() throws Exception {
        BusTrip originalTrip = busTripService.getTripById("MEM-TRIP-01");
        String formData = "id=MEM-TRIP-01&routeId=MEM-ROUTE-01&busId=MEM-BUS-01&status=PLANNED";
        HttpResponse<String> response = HttpClient.newHttpClient().send(HttpRequest.newBuilder(
                        URI.create("http://localhost:" + port + "/trips/MEM-TRIP-01"))
                .header("Content-Type", "application/x-www-form-urlencoded")
                .POST(HttpRequest.BodyPublishers.ofString(formData))
                .build(), HttpResponse.BodyHandlers.ofString());

        assertEquals(302, response.statusCode());
        BusTrip updatedTrip = busTripService.getTripById("MEM-TRIP-01");
        assertEquals(originalTrip.getStartTime(), updatedTrip.getStartTime());
        assertEquals(originalTrip.getArrivalTime(), updatedTrip.getArrivalTime());
    }

    @Test
    void seededTicketsSupportSeatValidationAndCrud() {
        assertThrows(IllegalArgumentException.class, () -> ticketService.bookTicket(
                new Ticket("MEM-TICKET-DUPLICATE-SEAT", "MEM-TRIP-01", "MEM-PASSENGER-02", "01A", 30.0)));

        Ticket addedTicket = ticketService.bookTicket(
                new Ticket("MEM-TICKET-CHECK", "MEM-TRIP-01", "MEM-PASSENGER-02", "02A", 30.0));
        assertEquals(11, ticketService.getAllTickets().size());
        assertTrue(busTripService.getTripById("MEM-TRIP-01").getTickets().stream()
                .anyMatch(ticket -> ticket.getId().equals(addedTicket.getId())));
        assertTrue(ticketService.deleteTicket(addedTicket.getId()));
        assertEquals(10, ticketService.getAllTickets().size());
        assertEquals(1, busTripService.getTripById("MEM-TRIP-01").getTickets().size());
    }

    @Test
    void rejectsDeletingRecordsWithDependentChildren() {
        assertThrows(IllegalStateException.class, () -> busStationService.deleteById("MEM-STATION-01"));
        assertThrows(IllegalStateException.class, () -> routeService.deleteRoute("MEM-ROUTE-01"));
        assertThrows(IllegalStateException.class, () -> busService.deleteById("MEM-BUS-01"));
        assertThrows(IllegalStateException.class, () -> busTripService.deleteTrip("MEM-TRIP-01"));
        assertEquals(1, ticketService.getTicketsByTrip("MEM-TRIP-01").size());
        assertEquals(1, busTripService.getTripById("MEM-TRIP-01").getAssignments().size());
    }

    @Test
    void enforcesTripTransitionsDepartureGuardAndBookingCutoff() {
        String busId = "TEST-BUS-GUARDS";
        String tripId = "TEST-TRIP-GUARDS";
        String ticketId = "TEST-TICKET-GUARDS";
        String assignmentId = "TEST-DUTY-GUARDS";
        busService.registerBus(new Bus(busId, "TEST-REG-GUARDS", 45,
                BusStatus.ACTIVE, "Guard Test Bus", 2024));
        BusTrip trip = busTripService.scheduleTrip(new BusTrip(tripId, "MEM-ROUTE-01", busId,
                LocalDateTime.of(2028, 1, 1, 8, 0),
                LocalDateTime.of(2028, 1, 1, 10, 0), TripStatus.PLANNED));
        ticketService.bookTicket(new Ticket(ticketId, tripId, "MEM-PASSENGER-01", "01A", 30.0));

        try {
            BusTrip activateRequest = new BusTrip(tripId, trip.getRouteId(), trip.getBusId(),
                    trip.getStartTime(), trip.getArrivalTime(), TripStatus.ACTIVE);
            assertThrows(IllegalStateException.class, () -> busTripService.updateTrip(tripId, activateRequest));

            dutyAssignmentService.assignDuty(new DutyAssignment(assignmentId, tripId, "MEM-STAFF-01",
                    DutyRole.PRIMARY_DRIVER));
            busTripService.updateTrip(tripId, activateRequest);
            assertThrows(IllegalStateException.class, () -> ticketService.updateTicket(ticketId,
                    new Ticket(ticketId, tripId, "MEM-PASSENGER-01", "02A", 30.0)));
            assertThrows(IllegalStateException.class, () -> busTripService.updateTripStatus(tripId, TripStatus.PLANNED));
            assertThrows(IllegalStateException.class, () -> busTripService.deleteTrip(tripId));

            busTripService.updateTripStatus(tripId, TripStatus.COMPLETED);
            assertThrows(IllegalStateException.class, () -> busTripService.updateTripStatus(tripId, TripStatus.ACTIVE));
            assertThrows(IllegalStateException.class, () -> busTripService.deleteTrip(tripId));
        } finally {
            ticketService.deleteTicket(ticketId);
            busTripRepository.findById(tripId).ifPresent(storedTrip -> {
                storedTrip.setStatus(TripStatus.PLANNED);
                busTripRepository.save(storedTrip);
            });
            busTripService.deleteTrip(tripId);
            busService.deleteById(busId);
        }
    }

    @Test
    void rejectsSeatOrdinalsAboveBusCapacity() {
        assertThrows(IllegalArgumentException.class, () -> ticketService.bookTicket(
                new Ticket("TEST-TICKET-OUT-OF-RANGE", "MEM-TRIP-01", "MEM-PASSENGER-02", "46A", 30.0)));
    }
}
