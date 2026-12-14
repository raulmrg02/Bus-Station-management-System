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
import java.time.format.DateTimeFormatter;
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
        BusTrip trip = seededTrip();
        assertEquals(1, trip.getTickets().size());
        assertEquals(1, trip.getAssignments().size());
        assertEquals(1, passengerService.getPassengerById(trip.getTickets().get(0).getPassengerId()).getTickets().size());
        Route route = routeService.getRouteById(trip.getRouteId());
        assertTrue(busStationService.getStationById(route.getOrigin().getId()).getTrips().size() > 0);
        assertTrue(route.getTrips().size() > 0);
    }

    @Test
    void derivesStationTripsFromTripsAndTheirRoutes() {
        List<BusStation> stations = busStationService.getAllStations();
        List<BusTrip> trips = busTripService.getAllTrips();

        assertEquals(10, stations.size());
        for (BusStation station : stations) {
            long expectedTripCount = trips.stream()
                    .filter(trip -> {
                        Route route = routeService.getRouteById(trip.getRouteId());
                        return station.getId().equals(route.getOrigin().getId())
                                || station.getId().equals(route.getDestination().getId());
                    })
                    .count();
            assertEquals(expectedTripCount, station.getTrips().size(), station.getId());
            assertEquals(2, station.getTrips().size(), station.getId());
        }
    }

    @Test
    void rendersTheSeededRecordsInAllModelTables() throws Exception {
        HttpClient client = HttpClient.newHttpClient();
        List<String> endpoints = List.of("buses", "stations", "routes", "trips", "passengers",
                "staff", "duty-assignments", "tickets");
        List<String> idPrefixes = List.of("B", "ST", "RT", "TR", "P", "SF", "DA", "T");

        for (int i = 0; i < endpoints.size(); i++) {
            String endpoint = endpoints.get(i);
            HttpResponse<String> response = client.send(HttpRequest.newBuilder(
                            URI.create("http://localhost:" + port + "/" + endpoint)).GET().build(),
                    HttpResponse.BodyHandlers.ofString());
            assertEquals(200, response.statusCode(), endpoint);
            assertEquals(11, response.body().split("<tr>", -1).length - 1, endpoint);
            assertTrue(response.body().matches("(?s).*\\b" + idPrefixes.get(i) + "-[A-F0-9]{8}\\b.*"), endpoint);
        }
    }

    @Test
    void showsTripManagerInDutyAssignmentRoleColumn() throws Exception {
        HttpResponse<String> response = HttpClient.newHttpClient().send(HttpRequest.newBuilder(
                        URI.create("http://localhost:" + port + "/duty-assignments")).GET().build(),
                HttpResponse.BodyHandlers.ofString());

        assertEquals(200, response.statusCode());
        assertTrue(response.body().contains("Trip Manager"));
    }

    @Test
    void showsExistingDatesWhenEditingATrip() throws Exception {
        BusTrip trip = seededTrip();
        HttpResponse<String> response = HttpClient.newHttpClient().send(HttpRequest.newBuilder(
                        URI.create("http://localhost:" + port + "/trips/" + trip.getId() + "/edit")).GET().build(),
                HttpResponse.BodyHandlers.ofString());

        assertEquals(200, response.statusCode());
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm");
        assertTrue(response.body().contains("id=\"startTime\" step=\"1\" name=\"startTime\" value=\""
                        + trip.getStartTime().format(formatter) + "\""),
                "Start time should render in datetime-local format");
        assertTrue(response.body().contains("id=\"arrivalTime\" step=\"1\" name=\"arrivalTime\" value=\""
                        + trip.getArrivalTime().format(formatter) + "\""),
                "Arrival time should render in datetime-local format");
    }

    @Test
    void preservesTripDatesWhenAnUpdateOmitsThem() throws Exception {
        BusTrip originalTrip = seededTrip();
        String formData = "id=" + originalTrip.getId() + "&routeId=" + originalTrip.getRouteId()
                + "&busId=" + originalTrip.getBusId() + "&status=PLANNED";
        HttpResponse<String> response = HttpClient.newHttpClient().send(HttpRequest.newBuilder(
                        URI.create("http://localhost:" + port + "/trips/" + originalTrip.getId()))
                .header("Content-Type", "application/x-www-form-urlencoded")
                .POST(HttpRequest.BodyPublishers.ofString(formData))
                .build(), HttpResponse.BodyHandlers.ofString());

        assertEquals(302, response.statusCode());
        BusTrip updatedTrip = busTripService.getTripById(originalTrip.getId());
        assertEquals(originalTrip.getStartTime(), updatedTrip.getStartTime());
        assertEquals(originalTrip.getArrivalTime(), updatedTrip.getArrivalTime());
    }

    @Test
    void seededTicketsSupportSeatValidationAndCrud() {
        BusTrip trip = seededTrip();
        Ticket existingTicket = trip.getTickets().get(0);
        String otherPassengerId = passengerService.getAllPassengers().stream()
                .map(Passenger::getId)
                .filter(id -> !id.equals(existingTicket.getPassengerId()))
                .findFirst().orElseThrow();
        assertThrows(IllegalArgumentException.class, () -> ticketService.bookTicket(
                new Ticket("TEST-TICKET-DUPLICATE-SEAT", trip.getId(), otherPassengerId,
                        existingTicket.getSeatNumber(), 30.0)));

        Ticket addedTicket = ticketService.bookTicket(
                new Ticket("TEST-TICKET-CHECK", trip.getId(), otherPassengerId, "45A", 30.0));
        assertEquals(11, ticketService.getAllTickets().size());
        assertTrue(busTripService.getTripById(trip.getId()).getTickets().stream()
                .anyMatch(ticket -> ticket.getId().equals(addedTicket.getId())));
        assertTrue(ticketService.deleteTicket(addedTicket.getId()));
        assertEquals(10, ticketService.getAllTickets().size());
        assertEquals(1, busTripService.getTripById(trip.getId()).getTickets().size());
    }

    @Test
    void rejectsDeletingRecordsWithDependentChildren() {
        BusTrip trip = seededTrip();
        Route route = routeService.getRouteById(trip.getRouteId());
        assertThrows(IllegalStateException.class, () -> busStationService.deleteById(route.getOrigin().getId()));
        assertThrows(IllegalStateException.class, () -> routeService.deleteRoute(route.getId()));
        assertThrows(IllegalStateException.class, () -> busService.deleteById(trip.getBusId()));
        assertThrows(IllegalStateException.class, () -> busTripService.deleteTrip(trip.getId()));
        assertEquals(1, ticketService.getTicketsByTrip(trip.getId()).size());
        assertEquals(1, busTripService.getTripById(trip.getId()).getAssignments().size());
    }

    @Test
    void enforcesTripTransitionsDepartureGuardAndBookingCutoff() {
        String busId = "TEST-BUS-GUARDS";
        String tripId = "TEST-TRIP-GUARDS";
        String ticketId = "TEST-TICKET-GUARDS";
        String assignmentId = "TEST-DUTY-GUARDS";
        BusTrip seededTrip = seededTrip();
        String passengerId = seededTrip.getTickets().get(0).getPassengerId();
        busService.registerBus(new Bus(busId, "TEST-REG-GUARDS", 45,
                BusStatus.ACTIVE, "Guard Test Bus", 2024));
        BusTrip trip = busTripService.scheduleTrip(new BusTrip(tripId, seededTrip.getRouteId(), busId,
                LocalDateTime.of(2028, 1, 1, 8, 0),
                LocalDateTime.of(2028, 1, 1, 10, 0), TripStatus.PLANNED));
        ticketService.bookTicket(new Ticket(ticketId, tripId, passengerId, "01A", 30.0));

        try {
            BusTrip activateRequest = new BusTrip(tripId, trip.getRouteId(), trip.getBusId(),
                    trip.getStartTime(), trip.getArrivalTime(), TripStatus.ACTIVE);
            assertThrows(IllegalStateException.class, () -> busTripService.updateTrip(tripId, activateRequest));

            String driverId = staffService.getAllDrivers().get(0).getId();
            dutyAssignmentService.assignDuty(new DutyAssignment(assignmentId, tripId, driverId,
                    DutyRole.PRIMARY_DRIVER));
            busTripService.updateTrip(tripId, activateRequest);
            assertThrows(IllegalStateException.class, () -> ticketService.updateTicket(ticketId,
                    new Ticket(ticketId, tripId, passengerId, "02A", 30.0)));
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
        BusTrip trip = seededTrip();
        int outOfRangeSeat = busService.getBusById(trip.getBusId()).getCapacity() + 1;
        assertThrows(IllegalArgumentException.class, () -> ticketService.bookTicket(
                new Ticket("TEST-TICKET-OUT-OF-RANGE", trip.getId(),
                        trip.getTickets().get(0).getPassengerId(), outOfRangeSeat + "A", 30.0)));
    }

    @Test
    void validatesDutyRolesByConcreteStaffTypeAndRejectsOverlaps() {
        String firstTripId = "TEST-STAFF-TRIP-1";
        String secondTripId = "TEST-STAFF-TRIP-2";
        String driverAssignmentId = "TEST-STAFF-DUTY-1";
        String managerAssignmentId = "TEST-STAFF-DUTY-2";
        LocalDateTime start = LocalDateTime.of(2030, 1, 1, 8, 0);
        String routeId = seededTrip().getRouteId();
        List<Bus> buses = busService.getAllBuses();
        String driverId = staffService.getAllDrivers().get(0).getId();
        String managerId = staffService.getAllTripManagers().get(0).getId();
        busTripService.scheduleTrip(new BusTrip(firstTripId, routeId, buses.get(0).getId(),
                start, start.plusHours(2), TripStatus.PLANNED));
        busTripService.scheduleTrip(new BusTrip(secondTripId, routeId, buses.get(1).getId(),
                start.plusHours(1), start.plusHours(3), TripStatus.PLANNED));

        try {
            assertThrows(IllegalArgumentException.class, () -> dutyAssignmentService.assignDuty(
                    new DutyAssignment(driverAssignmentId, firstTripId, driverId)));
            assertThrows(IllegalArgumentException.class, () -> dutyAssignmentService.assignDuty(
                    new DutyAssignment(managerAssignmentId, firstTripId, managerId, DutyRole.PRIMARY_DRIVER)));

            dutyAssignmentService.assignDuty(new DutyAssignment(driverAssignmentId, firstTripId,
                    driverId, DutyRole.PRIMARY_DRIVER));
            DutyAssignment managerAssignment = dutyAssignmentService.assignDuty(
                    new DutyAssignment(managerAssignmentId, firstTripId, managerId));
            assertNull(managerAssignment.getRole());
            assertThrows(IllegalArgumentException.class, () -> dutyAssignmentService.updateAssignment(
                    driverAssignmentId, new DutyAssignment(driverAssignmentId, firstTripId, driverId)));
            assertThrows(IllegalArgumentException.class, () -> dutyAssignmentService.updateAssignment(
                    managerAssignmentId, new DutyAssignment(managerAssignmentId, firstTripId, managerId,
                            DutyRole.RESERVE_DRIVER)));
            assertThrows(IllegalArgumentException.class, () -> dutyAssignmentService.assignDuty(
                    new DutyAssignment("TEST-STAFF-DUTY-OVERLAP", secondTripId, driverId,
                            DutyRole.RESERVE_DRIVER)));
        } finally {
            dutyAssignmentService.deleteAssignment(managerAssignmentId);
            dutyAssignmentService.deleteAssignment(driverAssignmentId);
            dutyAssignmentService.deleteAssignment("TEST-STAFF-DUTY-OVERLAP");
            busTripService.deleteTrip(firstTripId);
            busTripService.deleteTrip(secondTripId);
        }
    }

    @Test
    void preventsTakingDownBusesWithPlannedTrips() {
        Bus bus = busService.getBusById(seededTrip().getBusId());
        Bus downBus = new Bus(bus.getId(), bus.getRegistrationNumber(), bus.getCapacity(),
                BusStatus.DOWN, bus.getModel(), bus.getManufactureYear());
        assertThrows(IllegalStateException.class, () -> busService.updateBus(bus.getId(), downBus));
        assertEquals(BusStatus.ACTIVE, busService.getBusById(bus.getId()).getStatus());
    }

    private BusTrip seededTrip() {
        return busTripService.getAllTrips().stream()
                .filter(trip -> trip.getId().startsWith("TR-"))
                .findFirst().orElseThrow();
    }
}
