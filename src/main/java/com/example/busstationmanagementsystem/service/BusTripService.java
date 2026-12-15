package com.example.busstationmanagementsystem.service;

import com.example.busstationmanagementsystem.model.*;
import com.example.busstationmanagementsystem.repository.*;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.NoSuchElementException;
import java.util.Comparator;
import java.util.Map;

@Service
public class BusTripService {
    private final CrudRepository<BusTrip, String> busTripRepository;
    private final CrudRepository<Bus, String> busRepository;
    private final CrudRepository<Route, String> routeRepository;
    private final CrudRepository<BusStation, String> stationRepository;
    private final TicketService ticketService;
    private final DutyAssignmentService dutyAssignmentService;

    public BusTripService(CrudRepository<BusTrip, String> busTripRepository,
                          CrudRepository<Bus, String> busRepository,
                          CrudRepository<Route, String> routeRepository,
                          CrudRepository<BusStation, String> stationRepository,
                          TicketService ticketService,
                          DutyAssignmentService dutyAssignmentService) {
        this.busTripRepository = busTripRepository;
        this.busRepository = busRepository;
        this.routeRepository = routeRepository;
        this.stationRepository = stationRepository;
        this.ticketService = ticketService;
        this.dutyAssignmentService = dutyAssignmentService;
    }

    public BusTrip scheduleTrip(BusTrip trip) {
        if (trip.getId() == null || trip.getId().isBlank()) {
            throw new IllegalArgumentException("Bus trip ID cannot be empty");
        }
        if (trip.getStatus() != TripStatus.PLANNED) {
            throw new IllegalArgumentException("New trips must start in Planned status");
        }
        if (busTripRepository.findById(trip.getId()).isPresent()) {
            throw new IllegalArgumentException("Bus trip already exists with ID: " + trip.getId());
        }
        Route route = validateTrip(trip, null);
        BusTrip savedTrip = busTripRepository.save(trip);
        addTripToRouteAndStations(savedTrip, route);
        return savedTrip;
    }

    public BusTrip updateTrip(String id, BusTrip updatedTrip) {
        BusTrip existingTrip = busTripRepository.findById(id)
                .orElseThrow(() -> new NoSuchElementException("BusTrip not found: " + id));
        validateStatusTransition(existingTrip, updatedTrip.getStatus());
        if (updatedTrip.getStartTime() == null) {
            updatedTrip.setStartTime(existingTrip.getStartTime());
        }
        if (updatedTrip.getArrivalTime() == null) {
            updatedTrip.setArrivalTime(existingTrip.getArrivalTime());
        }
        Route route = validateTrip(updatedTrip, id);
        removeTripFromRouteAndStations(existingTrip);
        updatedTrip.setId(id);
        updatedTrip.setTickets(existingTrip.getTickets());
        updatedTrip.setAssignments(existingTrip.getAssignments());
        BusTrip savedTrip = busTripRepository.save(updatedTrip);
        addTripToRouteAndStations(savedTrip, route);
        return savedTrip;
    }

    public BusTrip getTripById(String id) {
        return busTripRepository.findById(id)
                .orElseThrow(() -> new NoSuchElementException("BusTrip not found: " + id));
    }

    public List<BusTrip> getAllTrips() {
        return busTripRepository.findAll();
    }

    public List<BusTrip> getAllTrips(String sortBy, String direction) {
        return getAllTrips(sortBy, direction, Map.of());
    }

    public List<BusTrip> getAllTrips(String sortBy, String direction, Map<String, String> filters) {
        Comparator<BusTrip> comparator = switch (sortBy == null ? "" : sortBy) {
            case "routeId" -> Sorting.comparingText(BusTrip::getRouteId);
            case "busId" -> Sorting.comparingText(BusTrip::getBusId);
            case "startTime" -> Sorting.comparing(BusTrip::getStartTime);
            case "arrivalTime" -> Sorting.comparing(BusTrip::getArrivalTime);
            case "status" -> Sorting.comparing(BusTrip::getStatus);
            default -> Sorting.comparingText(BusTrip::getId);
        };
        List<BusTrip> trips = Filtering.filter(busTripRepository.findAll(), filters, Map.of(
                "id", BusTrip::getId,
                "routeId", BusTrip::getRouteId,
                "busId", BusTrip::getBusId,
                "status", trip -> String.valueOf(trip.getStatus())));
        trips = Filtering.dateTimeRange(trips, filters, "startTime", BusTrip::getStartTime);
        trips = Filtering.dateTimeRange(trips, filters, "arrivalTime", BusTrip::getArrivalTime);
        return Sorting.sort(trips, comparator, direction);
    }

    public List<BusTrip> getTripsByRoute(String routeId) {
        return busTripRepository.findAll().stream()
                .filter(t -> routeId.equals(t.getRouteId()))
                .toList();
    }

    public BusTrip updateTripStatus(String tripId, TripStatus status) {
        BusTrip trip = getTripById(tripId);
        validateStatusTransition(trip, status);
        trip.setStatus(status);
        return busTripRepository.save(trip);
    }

    public BusTrip assignDuty(String tripId, DutyAssignment assignment) {
        assignment.setTripId(tripId);
        dutyAssignmentService.assignDuty(assignment);
        return getTripById(tripId);
    }

    public void deleteTrip(String id) {
        busTripRepository.findById(id).ifPresent(trip -> {
            if (trip.getStatus() == TripStatus.ACTIVE || trip.getStatus() == TripStatus.COMPLETED) {
                throw new IllegalStateException("Cannot delete an active or completed trip");
            }
            if (trip.getStatus() != TripStatus.PLANNED) {
                throw new IllegalStateException("Only planned trips can be deleted");
            }
            boolean hasTickets = !ticketService.getTicketsByTrip(id).isEmpty();
            if (hasTickets) {
                throw new IllegalStateException("Cannot delete a planned trip while tickets are assigned; cancel or refund them first");
            }
            dutyAssignmentService.getAllAssignments().stream()
                    .filter(assignment -> id.equals(assignment.getTripId()))
                    .map(assignment -> assignment.getId())
                    .toList()
                    .forEach(dutyAssignmentService::deleteAssignment);
            removeTripFromRouteAndStations(trip);
            busTripRepository.deleteById(id);
        });
    }

    private void validateStatusTransition(BusTrip trip, TripStatus newStatus) {
        TripStatus currentStatus = trip.getStatus();
        if (newStatus == null) {
            throw new IllegalArgumentException("Trip status is required");
        }
        if (currentStatus == null) {
            throw new IllegalStateException("Trip has no current status");
        }
        boolean allowed = currentStatus == newStatus
                || currentStatus == TripStatus.PLANNED && newStatus == TripStatus.ACTIVE
                || currentStatus == TripStatus.ACTIVE && newStatus == TripStatus.COMPLETED;
        if (!allowed) {
            throw new IllegalStateException("Invalid trip status transition: " + currentStatus + " -> " + newStatus);
        }
        if (currentStatus == TripStatus.PLANNED && newStatus == TripStatus.ACTIVE
                && dutyAssignmentService.getAllAssignments().stream()
                .noneMatch(assignment -> trip.getId().equals(assignment.getTripId())
                        && assignment.getRole() == DutyRole.PRIMARY_DRIVER)) {
            throw new IllegalStateException("Cannot activate a trip without a Primary Driver assignment");
        }
        if (currentStatus == TripStatus.PLANNED && newStatus == TripStatus.ACTIVE) {
            Bus bus = busRepository.findById(trip.getBusId())
                    .orElseThrow(() -> new NoSuchElementException("Assigned bus does not exist: " + trip.getBusId()));
            if (bus.getStatus() != BusStatus.ACTIVE) {
                throw new IllegalStateException("Cannot activate a trip with a non-active bus");
            }
        }
    }

    private Route validateTrip(BusTrip trip, String excludedId) {
        if (trip.getRouteId() == null || trip.getRouteId().isBlank()) {
            throw new IllegalArgumentException("Trip route is required");
        }
        if (trip.getBusId() == null || trip.getBusId().isBlank()) {
            throw new IllegalArgumentException("Trip bus is required");
        }
        if (trip.getStartTime() == null) {
            throw new IllegalArgumentException("Trip start time is required");
        }
        if (trip.getArrivalTime() == null) {
            throw new IllegalArgumentException("Trip arrival time is required");
        }
        Route route = routeRepository.findById(trip.getRouteId())
                .orElseThrow(() -> new NoSuchElementException("Assigned route does not exist: " + trip.getRouteId()));
        Bus bus = busRepository.findById(trip.getBusId())
                .orElseThrow(() -> new NoSuchElementException("Assigned bus does not exist: " + trip.getBusId()));
        if (bus.getStatus() != BusStatus.ACTIVE) {
            throw new IllegalStateException("Cannot schedule trip with a non-active bus");
        }
        if (!trip.getArrivalTime().isAfter(trip.getStartTime())) {
            throw new IllegalArgumentException("Arrival time must be after start time");
        }
        boolean overlapping = busTripRepository.findAll().stream()
                .filter(other -> excludedId == null || !excludedId.equals(other.getId()))
                .filter(other -> trip.getBusId().equals(other.getBusId()))
                .filter(other -> other.getStartTime() != null && other.getArrivalTime() != null)
                .anyMatch(other -> trip.getStartTime().isBefore(other.getArrivalTime())
                        && other.getStartTime().isBefore(trip.getArrivalTime()));
        if (overlapping) {
            throw new IllegalArgumentException("Bus " + trip.getBusId() + " is already assigned to an overlapping trip");
        }
        return route;
    }

    private void addTripToRouteAndStations(BusTrip trip, Route route) {
        Route storedRoute = routeRepository.findById(route.getId()).orElse(route);
        addIfMissing(storedRoute.getTrips(), trip);
        routeRepository.save(storedRoute);
        addTripToStation(trip, storedRoute.getOrigin());
        addTripToStation(trip, storedRoute.getDestination());
    }

    private void addTripToStation(BusTrip trip, BusStation station) {
        if (station == null) {
            return;
        }
        stationRepository.findById(station.getId()).ifPresent(storedStation -> {
            addIfMissing(storedStation.getTrips(), trip);
            stationRepository.save(storedStation);
        });
    }

    private void addIfMissing(List<BusTrip> trips, BusTrip trip) {
        if (trips.stream().noneMatch(existing -> trip.getId().equals(existing.getId()))) {
            trips.add(trip);
        }
    }

    private void removeTripFromRouteAndStations(BusTrip trip) {
        routeRepository.findById(trip.getRouteId()).ifPresent(route -> {
            route.getTrips().removeIf(existing -> trip.getId().equals(existing.getId()));
            routeRepository.save(route);
            removeTripFromStation(route.getOrigin(), trip);
            removeTripFromStation(route.getDestination(), trip);
        });
    }

    private void removeTripFromStation(BusStation station, BusTrip trip) {
        if (station == null) {
            return;
        }
        stationRepository.findById(station.getId()).ifPresent(storedStation -> {
            storedStation.getTrips().removeIf(existing -> trip.getId().equals(existing.getId()));
            stationRepository.save(storedStation);
        });
    }
}