package com.example.busstationmanagementsystem.service;

import com.example.busstationmanagementsystem.model.DutyAssignment;
import com.example.busstationmanagementsystem.model.BusStation;
import com.example.busstationmanagementsystem.model.BusTrip;
import com.example.busstationmanagementsystem.model.Driver;
import com.example.busstationmanagementsystem.model.Route;
import com.example.busstationmanagementsystem.model.Staff;
import com.example.busstationmanagementsystem.model.TripManager;
import com.example.busstationmanagementsystem.model.TripStatus;
import com.example.busstationmanagementsystem.repository.CrudRepository;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.NoSuchElementException;
import java.util.Comparator;
import java.util.Map;

@Service
public class DutyAssignmentService {
    private final CrudRepository<DutyAssignment, String> assignmentRepository;
    private final CrudRepository<BusTrip, String> busTripRepository;
    private final CrudRepository<Staff, String> staffRepository;
    private final CrudRepository<Route, String> routeRepository;
    private final CrudRepository<BusStation, String> stationRepository;

    public DutyAssignmentService(CrudRepository<DutyAssignment, String> assignmentRepository,
                                 CrudRepository<BusTrip, String> busTripRepository,
                                 CrudRepository<Staff, String> staffRepository,
                                 CrudRepository<Route, String> routeRepository,
                                 CrudRepository<BusStation, String> stationRepository) {
        this.assignmentRepository = assignmentRepository;
        this.busTripRepository = busTripRepository;
        this.staffRepository = staffRepository;
        this.routeRepository = routeRepository;
        this.stationRepository = stationRepository;
    }

    public DutyAssignment assignDuty(DutyAssignment assignment) {
        if (assignment.getId() == null || assignment.getId().isBlank()) {
            throw new IllegalArgumentException("Duty assignment ID cannot be empty");
        }
        if (assignmentRepository.findById(assignment.getId()).isPresent()) {
            throw new IllegalArgumentException("Duty assignment already exists with ID: " + assignment.getId());
        }
        BusTrip trip = getTrip(assignment.getTripId());
        Staff staff = getStaff(assignment.getStaffId());
        validateRole(assignment, staff);
        checkNotDuplicate(assignment, null);
        checkNoStaffOverlap(assignment, trip, null);
        DutyAssignment saved = assignmentRepository.save(assignment);
        addAssignmentToTrip(saved);
        addAssignmentToStaff(saved, staff);
        syncTripReferences(assignment.getTripId());
        return saved;
    }

    public List<DutyAssignment> getAllAssignments() {
        return assignmentRepository.findAll();
    }

    public List<DutyAssignment> getAllAssignments(String sortBy, String direction) {
        return getAllAssignments(sortBy, direction, Map.of());
    }

    public List<DutyAssignment> getAllAssignments(String sortBy, String direction, Map<String, String> filters) {
        Comparator<DutyAssignment> comparator = switch (sortBy == null ? "" : sortBy) {
            case "tripId" -> Sorting.comparingText(DutyAssignment::getTripId);
            case "staffId" -> Sorting.comparingText(DutyAssignment::getStaffId);
            case "role" -> Sorting.comparingText(assignment -> assignment.getRole() == null
                    ? "Trip Manager"
                    : assignment.getRole().name());
            default -> Sorting.comparingText(DutyAssignment::getId);
        };
        List<DutyAssignment> assignments = Filtering.filter(assignmentRepository.findAll(), filters, Map.of(
                "id", DutyAssignment::getId,
                "tripId", DutyAssignment::getTripId,
                "staffId", DutyAssignment::getStaffId,
                "role", assignment -> assignment.getRole() == null
                        ? "Trip Manager"
                        : assignment.getRole().name()));
        return Sorting.sort(assignments, comparator, direction);
    }

    public DutyAssignment updateAssignment(String id, DutyAssignment updatedAssignment) {
        DutyAssignment existingAssignment = assignmentRepository.findById(id)
                .orElseThrow(() -> new NoSuchElementException("Duty assignment not found: " + id));
        BusTrip updatedTrip = getTrip(updatedAssignment.getTripId());
        Staff updatedStaff = getStaff(updatedAssignment.getStaffId());
        validateRole(updatedAssignment, updatedStaff);
        checkNotDuplicate(updatedAssignment, id);
        checkNoStaffOverlap(updatedAssignment, updatedTrip, id);
        updatedAssignment.setId(id);
        DutyAssignment saved = assignmentRepository.save(updatedAssignment);
        String oldTripId = existingAssignment.getTripId();
        String newTripId = saved.getTripId();
        if (oldTripId != null) {
            busTripRepository.findById(oldTripId).ifPresent(trip -> {
                trip.getAssignments().removeIf(assignment -> id.equals(assignment.getId()));
                busTripRepository.save(trip);
            });
            syncTripReferences(oldTripId);
        }
        staffRepository.findById(existingAssignment.getStaffId()).ifPresent(staff -> {
            staff.getAssignments().removeIf(assignment -> id.equals(assignment.getId()));
            staffRepository.save(staff);
        });
        if (newTripId != null) {
            busTripRepository.findById(newTripId).ifPresent(trip -> {
                trip.getAssignments().removeIf(assignment -> id.equals(assignment.getId()));
                trip.getAssignments().add(saved);
                busTripRepository.save(trip);
            });
            syncTripReferences(newTripId);
        }
        addAssignmentToStaff(saved, updatedStaff);
        return saved;
    }

    public DutyAssignment getAssignmentById(String id) {
        return assignmentRepository.findById(id)
                .orElseThrow(() -> new NoSuchElementException("Duty assignment not found: " + id));
    }

    public void deleteAssignment(String id) {
        assignmentRepository.findById(id).ifPresent(assignment -> {
            if (assignment.getTripId() != null) {
                busTripRepository.findById(assignment.getTripId()).ifPresent(trip -> {
                    trip.getAssignments().removeIf(a -> id.equals(a.getId()));
                    busTripRepository.save(trip);
                });
                syncTripReferences(assignment.getTripId());
            }
            staffRepository.findById(assignment.getStaffId()).ifPresent(staff -> {
                staff.getAssignments().removeIf(existing -> id.equals(existing.getId()));
                staffRepository.save(staff);
            });
        });

        assignmentRepository.deleteById(id);
    }

    private void checkNotDuplicate(DutyAssignment assignment, String excludedId) {
        boolean duplicate = assignmentRepository.findAll().stream()
                .filter(existing -> excludedId == null || !excludedId.equals(existing.getId()))
                .anyMatch(existing -> assignment.getTripId().equals(existing.getTripId())
                        && assignment.getStaffId().equals(existing.getStaffId()));
        if (duplicate) {
            throw new IllegalArgumentException("Staff member " + assignment.getStaffId()
                    + " is already assigned to trip " + assignment.getTripId());
        }
    }

    private void validateRole(DutyAssignment assignment, Staff staff) {
        if (staff instanceof Driver && assignment.getRole() == null) {
            throw new IllegalArgumentException("A Driver must have the Primary Driver or Reserve Driver role");
        }
        if (staff instanceof TripManager && assignment.getRole() != null) {
            throw new IllegalArgumentException("A Trip Manager cannot have a driver role");
        }
        if (!(staff instanceof Driver) && !(staff instanceof TripManager)) {
            throw new IllegalArgumentException("Unsupported staff type for duty assignment");
        }
    }

    private void checkNoStaffOverlap(DutyAssignment assignment, BusTrip assignedTrip, String excludedId) {
        if (assignedTrip.getStatus() == TripStatus.COMPLETED
                || assignedTrip.getStartTime() == null || assignedTrip.getArrivalTime() == null) {
            return;
        }
        List<BusTrip> trips = busTripRepository.findAll();
        boolean overlapping = assignmentRepository.findAll().stream()
                .filter(existing -> assignment.getStaffId().equals(existing.getStaffId()))
                .filter(existing -> excludedId == null || !excludedId.equals(existing.getId()))
                .filter(existing -> !assignment.getTripId().equals(existing.getTripId()))
                .map(existing -> trips.stream()
                        .filter(trip -> existing.getTripId().equals(trip.getId()))
                        .findFirst()
                        .orElse(null))
                .filter(existingTrip -> existingTrip != null
                        && existingTrip.getStatus() != TripStatus.COMPLETED
                        && existingTrip.getStartTime() != null
                        && existingTrip.getArrivalTime() != null)
                .anyMatch(existingTrip -> existingTrip.getStartTime().isBefore(assignedTrip.getArrivalTime())
                        && existingTrip.getArrivalTime().isAfter(assignedTrip.getStartTime()));
        if (overlapping) {
            throw new IllegalArgumentException("Staff member " + assignment.getStaffId()
                    + " is already assigned to an overlapping trip");
        }
    }

    private void syncTripReferences(String tripId) {
        busTripRepository.findById(tripId).ifPresent(trip -> {
            routeRepository.findById(trip.getRouteId()).ifPresent(route -> {
                replaceTrip(route.getTrips(), trip);
                routeRepository.save(route);
                syncStation(route.getOrigin(), trip, stationRepository);
                syncStation(route.getDestination(), trip, stationRepository);
            });
        });
    }

    private void syncStation(BusStation station, BusTrip trip,
                             CrudRepository<BusStation, String> stationRepository) {
        if (station == null) {
            return;
        }
        stationRepository.findById(station.getId()).ifPresent(storedStation -> {
            replaceTrip(storedStation.getTrips(), trip);
            stationRepository.save(storedStation);
        });
    }

    private void replaceTrip(List<BusTrip> trips, BusTrip trip) {
        trips.removeIf(existing -> trip.getId().equals(existing.getId()));
        trips.add(trip);
    }

    private BusTrip getTrip(String id) {
        if (id == null || id.isBlank()) {
            throw new IllegalArgumentException("Trip is required");
        }
        return busTripRepository.findById(id)
                .orElseThrow(() -> new NoSuchElementException("Trip not found: " + id));
    }

    private Staff getStaff(String id) {
        if (id == null || id.isBlank()) {
            throw new IllegalArgumentException("Staff member is required");
        }
        return staffRepository.findById(id)
                .orElseThrow(() -> new NoSuchElementException("Staff member not found: " + id));
    }

    private void addAssignmentToTrip(DutyAssignment assignment) {
        busTripRepository.findById(assignment.getTripId()).ifPresent(trip -> {
            trip.getAssignments().removeIf(existing -> assignment.getId().equals(existing.getId()));
            trip.getAssignments().add(assignment);
            busTripRepository.save(trip);
        });
    }

    private void addAssignmentToStaff(DutyAssignment assignment, Staff staff) {
        staff.getAssignments().removeIf(existing -> assignment.getId().equals(existing.getId()));
        staff.getAssignments().add(assignment);
        staffRepository.save(staff);
    }
}