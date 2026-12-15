package com.example.busstationmanagementsystem.service;

import com.example.busstationmanagementsystem.model.BusStation;
import com.example.busstationmanagementsystem.model.BusTrip;
import com.example.busstationmanagementsystem.model.Route;
import com.example.busstationmanagementsystem.repository.CrudRepository;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.Comparator;
import java.util.Map;

@Service
public class BusStationService {
    private final CrudRepository<BusStation, String> stationRepository;
    private final RouteService routeService;
    private final BusTripService busTripService;

    public BusStationService(CrudRepository<BusStation, String> stationRepository,
                             RouteService routeService,
                             BusTripService busTripService) {
        this.stationRepository = stationRepository;
        this.routeService = routeService;
        this.busTripService = busTripService;
    }

    public BusStation registerStation(BusStation station) {
        if (station.getId() == null || station.getId().isBlank()) {
            throw new IllegalArgumentException("Station ID cannot be empty");
        }
        if (stationRepository.findById(station.getId()).isPresent()) {
            throw new IllegalArgumentException("Station already exists with ID: " + station.getId());
        }
        checkNameAndCityUnique(station, null);
        return stationRepository.save(station);
    }

    public BusStation getStationById(String id) {
        BusStation station = stationRepository.findById(id)
                .orElseThrow(() -> new NoSuchElementException("Station not found: " + id));
        populateTrips(List.of(station));
        return station;
    }

    public BusStation updateStation(String id, BusStation updatedStation) {
        BusStation existingStation = stationRepository.findById(id)
                .orElseThrow(() -> new NoSuchElementException("Station not found: " + id));
        checkNameAndCityUnique(updatedStation, id);
        updatedStation.setId(id);
        updatedStation.setTrips(existingStation.getTrips());
        BusStation savedStation = stationRepository.save(updatedStation);
        routeService.updateStationReference(savedStation);
        return savedStation;
    }

    private void checkNameAndCityUnique(BusStation station, String excludedId) {
        if (station.getName() == null || station.getCity() == null) {
            return;
        }
        boolean duplicate = stationRepository.findAll().stream()
                .filter(existing -> excludedId == null || !excludedId.equals(existing.getId()))
                .anyMatch(existing -> station.getName().trim().equalsIgnoreCase(existing.getName() == null ? "" : existing.getName().trim())
                        && station.getCity().trim().equalsIgnoreCase(existing.getCity() == null ? "" : existing.getCity().trim()));
        if (duplicate) {
            throw new IllegalArgumentException("A station named " + station.getName() + " already exists in " + station.getCity());
        }
    }

    public void deleteById(String id) {
        boolean hasRoutes = routeService.getAllRoutes().stream()
                .filter(route -> route.getOrigin() != null && id.equals(route.getOrigin().getId())
                        || route.getDestination() != null && id.equals(route.getDestination().getId()))
                .findAny()
                .isPresent();
        if (hasRoutes) {
            throw new IllegalStateException("Cannot delete station " + id + " while routes reference it");
        }
        stationRepository.deleteById(id);
    }

    public List<BusStation> getAllStations() {
        List<BusStation> stations = stationRepository.findAll();
        populateTrips(stations);
        return stations;
    }

    public List<BusStation> getAllStations(String sortBy, String direction) {
        return getAllStations(sortBy, direction, Map.of());
    }

    public List<BusStation> getAllStations(String sortBy, String direction, Map<String, String> filters) {
        List<BusStation> stations = getAllStations();
        Comparator<BusStation> comparator = switch (sortBy == null ? "" : sortBy) {
            case "name" -> Sorting.comparingText(BusStation::getName);
            case "city" -> Sorting.comparingText(BusStation::getCity);
            case "trips" -> Sorting.comparing(station -> station.getTrips().size());
            default -> Sorting.comparingText(BusStation::getId);
        };
        stations = Filtering.filter(stations, filters, Map.of(
                "id", BusStation::getId,
                "name", BusStation::getName,
                "city", BusStation::getCity));
        stations = Filtering.numberRange(stations, filters, "trips",
                station -> station.getTrips().size());
        return Sorting.sort(stations, comparator, direction);
    }

    private void populateTrips(List<BusStation> stations) {
        Map<String, Route> routesById = new HashMap<>();
        for (Route route : routeService.getAllRoutes()) {
            routesById.put(route.getId(), route);
        }

        Map<String, List<BusTrip>> tripsByStationId = new HashMap<>();
        for (BusTrip trip : busTripService.getAllTrips()) {
            Route route = routesById.get(trip.getRouteId());
            if (route == null) {
                continue;
            }
            addTrip(tripsByStationId, route.getOrigin(), trip);
            addTrip(tripsByStationId, route.getDestination(), trip);
        }

        for (BusStation station : stations) {
            station.setTrips(new ArrayList<>(tripsByStationId.getOrDefault(station.getId(), List.of())));
        }
    }

    private void addTrip(Map<String, List<BusTrip>> tripsByStationId, BusStation station, BusTrip trip) {
        if (station == null) {
            return;
        }
        List<BusTrip> trips = tripsByStationId.computeIfAbsent(station.getId(), ignored -> new ArrayList<>());
        if (trips.stream().noneMatch(existing -> existing.getId().equals(trip.getId()))) {
            trips.add(trip);
        }
    }
}