package com.example.busstationmanagementsystem.service;

import com.example.busstationmanagementsystem.model.Bus;
import com.example.busstationmanagementsystem.model.BusStatus;
import com.example.busstationmanagementsystem.model.TripStatus;
import com.example.busstationmanagementsystem.repository.CrudRepository;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.NoSuchElementException;
import java.util.Comparator;
import java.util.Map;

@Service
public class BusService {
    private final CrudRepository<Bus, String> busRepository;
    private final BusTripService busTripService;

    public BusService(CrudRepository<Bus, String> busRepository, BusTripService busTripService) {
        this.busRepository = busRepository;
        this.busTripService = busTripService;
    }

    public Bus registerBus(Bus bus) {
        if (bus.getId() == null || bus.getId().isBlank()) {
            throw new IllegalArgumentException("Bus ID cannot be empty");
        }
        if (busRepository.findById(bus.getId()).isPresent()) {
            throw new IllegalArgumentException("Bus already exists with ID: " + bus.getId());
        }
        checkRegistrationNumberUnique(bus, null);
        return busRepository.save(bus);
    }

    public Bus getBusById(String id) {
        return busRepository.findById(id)
                .orElseThrow(() -> new NoSuchElementException("Bus not found: " + id));
    }

    public Bus updateBus(String id, Bus updatedBus) {
        busRepository.findById(id)
                .orElseThrow(() -> new NoSuchElementException("Bus not found: " + id));
        if (updatedBus.getStatus() == BusStatus.DOWN
                && busTripService.getAllTrips().stream()
                .anyMatch(trip -> id.equals(trip.getBusId()) && trip.getStatus() == TripStatus.PLANNED)) {
            throw new IllegalStateException("Cannot mark bus " + id
                    + " as Down while planned trips are assigned; reassign those trips first");
        }
        checkRegistrationNumberUnique(updatedBus, id);
        updatedBus.setId(id);
        return busRepository.save(updatedBus);
    }

    private void checkRegistrationNumberUnique(Bus bus, String excludedId) {
        if (bus.getRegistrationNumber() == null) {
            return;
        }
        boolean duplicate = busRepository.findAll().stream()
                .filter(existing -> excludedId == null || !excludedId.equals(existing.getId()))
                .anyMatch(existing -> bus.getRegistrationNumber().trim()
                        .equalsIgnoreCase(existing.getRegistrationNumber() == null ? "" : existing.getRegistrationNumber().trim()));
        if (duplicate) {
            throw new IllegalArgumentException("A bus with registration number " + bus.getRegistrationNumber() + " already exists");
        }
    }

    public void deleteById(String id) {
        boolean hasTrips = busTripService.getAllTrips().stream()
                .filter(trip -> id.equals(trip.getBusId()))
                .findAny()
                .isPresent();
        if (hasTrips) {
            throw new IllegalStateException("Cannot delete bus " + id + " while trips reference it");
        }
        busRepository.deleteById(id);
    }

    public List<Bus> getAllBuses() {
        return busRepository.findAll();
    }

    public List<Bus> getAllBuses(String sortBy, String direction) {
        return getAllBuses(sortBy, direction, Map.of());
    }

    public List<Bus> getAllBuses(String sortBy, String direction, Map<String, String> filters) {
        Comparator<Bus> comparator = switch (sortBy == null ? "" : sortBy) {
            case "registrationNumber" -> Sorting.comparingText(Bus::getRegistrationNumber);
            case "capacity" -> Sorting.comparing(Bus::getCapacity);
            case "model" -> Sorting.comparingText(Bus::getModel);
            case "manufactureYear" -> Sorting.comparing(Bus::getManufactureYear);
            case "status" -> Sorting.comparing(Bus::getStatus);
            default -> Sorting.comparingText(Bus::getId);
        };
        List<Bus> buses = Filtering.filter(busRepository.findAll(), filters, Map.of(
                "id", Bus::getId,
                "registrationNumber", Bus::getRegistrationNumber,
                "model", Bus::getModel,
                "status", bus -> String.valueOf(bus.getStatus())));
        buses = Filtering.numberRange(buses, filters, "capacity", Bus::getCapacity);
        buses = Filtering.numberRange(buses, filters, "manufactureYear", Bus::getManufactureYear);
        return Sorting.sort(buses, comparator, direction);
    }
}