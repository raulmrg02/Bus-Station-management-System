package com.example.busstationmanagementsystem.config;

import com.example.busstationmanagementsystem.model.*;
import com.example.busstationmanagementsystem.service.*;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Component
public class MemoryDataInitializer implements ApplicationRunner {
    private static final int SAMPLE_COUNT = 10;
    private static final List<BusSeed> BUSES = List.of(
            new BusSeed("B 123 ABC", 49, "Mercedes-Benz Tourismo", 2022),
            new BusSeed("CJ 45 DEF", 51, "Setra S 515 HD", 2021),
            new BusSeed("BV 10 GHI", 53, "MAN Lion's Coach", 2020),
            new BusSeed("SB 20 JKL", 49, "Volvo 9700", 2019),
            new BusSeed("BH 30 MNO", 51, "Scania Touring", 2023),
            new BusSeed("TM 40 PQR", 45, "Mercedes-Benz Intouro", 2022),
            new BusSeed("AR 50 STU", 48, "Iveco Crossway", 2021),
            new BusSeed("SV 60 VWX", 49, "Setra S 516 HD", 2020),
            new BusSeed("IS 70 YZA", 51, "Temsa Maraton", 2023),
            new BusSeed("BC 80 BCD", 53, "Van Hool TX16 Astron", 2018));
    private static final List<StationSeed> STATIONS = List.of(
            new StationSeed("Autogara Militari", "București"),
            new StationSeed("Autogara Bartolomeu", "Brașov"),
            new StationSeed("Autogara Sibiu", "Sibiu"),
            new StationSeed("Autogara Oradea", "Oradea"),
            new StationSeed("Autogara Beta", "Cluj-Napoca"),
            new StationSeed("Autogara Normandia", "Timișoara"),
            new StationSeed("Autogara Pletl", "Arad"),
            new StationSeed("Autogara Suceava", "Suceava"),
            new StationSeed("Autogara Codreanu", "Iași"),
            new StationSeed("Autogara Bacău", "Bacău"));
    private static final List<Long> ROUTE_DISTANCES_KM = List.of(170L, 145L, 290L, 155L, 320L,
            55L, 430L, 145L, 130L, 300L);
    private static final List<PassengerSeed> PASSENGERS = List.of(
            new PassengerSeed("Andrei Popescu", "RON", "andrei.popescu@example.com"),
            new PassengerSeed("Maria Ionescu", "RON", "maria.ionescu@example.com"),
            new PassengerSeed("Elena Dumitru", "EUR", "elena.dumitru@example.com"),
            new PassengerSeed("Mihai Stan", "RON", "mihai.stan@example.com"),
            new PassengerSeed("Ioana Radu", "RON", "ioana.radu@example.com"),
            new PassengerSeed("Alexandru Matei", "EUR", "alexandru.matei@example.com"),
            new PassengerSeed("Ana Marinescu", "RON", "ana.marinescu@example.com"),
            new PassengerSeed("Vlad Georgescu", "RON", "vlad.georgescu@example.com"),
            new PassengerSeed("Diana Popa", "EUR", "diana.popa@example.com"),
            new PassengerSeed("Radu Munteanu", "RON", "radu.munteanu@example.com"));
    private static final List<String> STAFF_NAMES = List.of(
            "Ion Pavel", "Cristina Enache", "Ștefan Ilie", "Laura Dobre", "George Nistor",
            "Oana Marinescu", "Paul Vasile", "Irina Tudor", "Dan Matei", "Alina Stoica");

    private final BusService busService;
    private final BusStationService busStationService;
    private final RouteService routeService;
    private final BusTripService busTripService;
    private final PassengerService passengerService;
    private final StaffService staffService;
    private final DutyAssignmentService dutyAssignmentService;
    private final TicketService ticketService;
    private final StorageSelection storageSelection;

    public MemoryDataInitializer(BusService busService,
                                 BusStationService busStationService,
                                 RouteService routeService,
                                 BusTripService busTripService,
                                 PassengerService passengerService,
                                 StaffService staffService,
                                 DutyAssignmentService dutyAssignmentService,
                                 TicketService ticketService,
                                 StorageSelection storageSelection) {
        this.busService = busService;
        this.busStationService = busStationService;
        this.routeService = routeService;
        this.busTripService = busTripService;
        this.passengerService = passengerService;
        this.staffService = staffService;
        this.dutyAssignmentService = dutyAssignmentService;
        this.ticketService = ticketService;
        this.storageSelection = storageSelection;
    }

    @Override
    public void run(ApplicationArguments args) {
        StorageType previousSelection = storageSelection.getSelected();
        storageSelection.select(StorageType.MEMORY);
        try {
            initializeMemoryStorage();
        } finally {
            storageSelection.select(previousSelection);
        }
    }

    private void initializeMemoryStorage() {
        List<BusStation> stations = new ArrayList<>();
        List<Route> routes = new ArrayList<>();
        List<BusTrip> trips = new ArrayList<>();
        List<Staff> staffMembers = new ArrayList<>();
        List<Passenger> passengers = new ArrayList<>();
        List<String> busIds = new ArrayList<>();

        for (int i = 1; i <= SAMPLE_COUNT; i++) {
            BusSeed busSeed = BUSES.get(i - 1);
            Bus bus = busService.registerBus(new Bus(IdGenerator.generate("B"), busSeed.registrationNumber(),
                    busSeed.capacity(), BusStatus.ACTIVE, busSeed.model(), busSeed.manufactureYear()));
            busIds.add(bus.getId());

            StationSeed stationSeed = STATIONS.get(i - 1);
            BusStation station = new BusStation(IdGenerator.generate("ST"),
                    stationSeed.name(), stationSeed.city());
            stations.add(busStationService.registerStation(station));

            PassengerSeed passengerSeed = PASSENGERS.get(i - 1);
            Passenger passenger = new Passenger(IdGenerator.generate("P"), passengerSeed.name(),
                    passengerSeed.currency(), passengerSeed.email());
            passengers.add(passengerService.createPassenger(passenger));

            Staff staff = i % 2 == 1
                    ? new Driver(IdGenerator.generate("SF"), STAFF_NAMES.get(i - 1), 5 + i)
                    : new TripManager(IdGenerator.generate("SF"), STAFF_NAMES.get(i - 1), "EMP-" + i);
            staffMembers.add(staffService.registerStaff(staff));
        }

        for (int i = 0; i < SAMPLE_COUNT; i++) {
            BusStation origin = stations.get(i);
            BusStation destination = stations.get((i + 1) % SAMPLE_COUNT);
            Route route = new Route(IdGenerator.generate("RT"), origin, destination,
                    BigDecimal.valueOf(ROUTE_DISTANCES_KM.get(i)));
            routeService.createRoute(route);
            routes.add(routeService.getRouteById(route.getId()));
        }

        for (int i = 0; i < SAMPLE_COUNT; i++) {
            LocalDateTime startTime = LocalDateTime.of(2027, 1, i + 1, 8, 0);
            long travelHours = Math.max(1, (ROUTE_DISTANCES_KM.get(i) + 59) / 60);
            BusTrip trip = new BusTrip(IdGenerator.generate("TR"), routes.get(i).getId(), busIds.get(i),
                    startTime, startTime.plusHours(travelHours), TripStatus.PLANNED);
            trips.add(busTripService.scheduleTrip(trip));
        }

        for (int i = 0; i < SAMPLE_COUNT; i++) {
            String suffix = String.format("%02d", i + 1);
            Staff staff = staffMembers.get(i);
            dutyAssignmentService.assignDuty(new DutyAssignment(IdGenerator.generate("DA"),
                    trips.get(i).getId(), staff.getId(),
                    staff instanceof Driver
                            ? i % 2 == 0 ? DutyRole.PRIMARY_DRIVER : DutyRole.RESERVE_DRIVER
                            : null));

            ticketService.bookTicket(new Ticket(IdGenerator.generate("T"), trips.get(i).getId(),
                    passengers.get(i).getId(), suffix + "A",
                    BigDecimal.valueOf(ROUTE_DISTANCES_KM.get(i) * 0.25).doubleValue()));
        }
    }

    private record BusSeed(String registrationNumber, int capacity, String model, int manufactureYear) {
    }

    private record StationSeed(String name, String city) {
    }

    private record PassengerSeed(String name, String currency, String email) {
    }
}
