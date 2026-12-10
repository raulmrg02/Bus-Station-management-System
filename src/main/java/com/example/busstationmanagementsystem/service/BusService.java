package com.example.busstationmanagementsystem.service;

import com.example.busstationmanagementsystem.model.Bus;
import com.example.busstationmanagementsystem.model.BusStatus;
import com.example.busstationmanagementsystem.model.TripStatus;
import com.example.busstationmanagementsystem.repository.CrudRepository;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.NoSuchElementException;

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
}