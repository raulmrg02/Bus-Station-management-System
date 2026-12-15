package com.example.busstationmanagementsystem;

import com.example.busstationmanagementsystem.repository.BusRepository.BusFileRepository;
import com.example.busstationmanagementsystem.repository.BusStationRepository.BusStationFileRepository;
import com.example.busstationmanagementsystem.repository.BusTripRepository.BusTripFileRepository;
import com.example.busstationmanagementsystem.repository.DutyAssignmentRepository.DutyAssignmentFileRepository;
import com.example.busstationmanagementsystem.repository.PassengerRepository.PassengerFileRepository;
import com.example.busstationmanagementsystem.repository.RouteRepository.RouteFileRepository;
import com.example.busstationmanagementsystem.repository.StaffRepository.StaffFileRepository;
import com.example.busstationmanagementsystem.repository.TicketRepository.TicketFileRepository;
import org.junit.jupiter.api.AfterAll;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("file")
class FileCrudWorkflowTests extends AbstractCrudWorkflowTests {
    private static final Path DATA_DIRECTORY = Path.of("target", "crud-workflow-file-data-" + UUID.randomUUID())
            .toAbsolutePath();

    @DynamicPropertySource
    static void configureDataDirectory(DynamicPropertyRegistry registry) {
        registry.add("busstation.data-directory", () -> DATA_DIRECTORY.toString());
    }

    @Override
    protected void verifyPersistedState() {
        assertEquals("Updated Model", new BusFileRepository(DATA_DIRECTORY.toString())
                .findById("CRUD-BUS").orElseThrow().getModel());
        assertEquals("Updated Station A", new BusStationFileRepository(DATA_DIRECTORY.toString())
                .findById("CRUD-STATION-A").orElseThrow().getName());
        assertEquals("Updated Station A", new RouteFileRepository(DATA_DIRECTORY.toString())
                .findById("CRUD-ROUTE").orElseThrow().getOrigin().getName());
        assertEquals(1, new BusTripFileRepository(DATA_DIRECTORY.toString())
                .findById("CRUD-TRIP").orElseThrow().getTickets().size());
        assertEquals("Updated Passenger", new PassengerFileRepository(DATA_DIRECTORY.toString())
                .findById("CRUD-PASSENGER").orElseThrow().getName());
        assertTrue(new StaffFileRepository(DATA_DIRECTORY.toString())
                .findById("CRUD-STAFF").orElseThrow().getAssignments().stream()
                .anyMatch(assignment -> assignment.getId().equals("CRUD-ASSIGNMENT")));
        assertNull(new DutyAssignmentFileRepository(DATA_DIRECTORY.toString())
                .findById("CRUD-ASSIGNMENT").orElseThrow().getRole());
        assertEquals("02A", new TicketFileRepository(DATA_DIRECTORY.toString())
                .findById("CRUD-TICKET").orElseThrow().getSeatNumber());
    }

    @AfterAll
    static void removeTemporaryData() throws IOException {
        if (Files.exists(DATA_DIRECTORY)) {
            try (var paths = Files.walk(DATA_DIRECTORY)) {
                paths.sorted(Comparator.reverseOrder()).forEach(path -> {
                    try {
                        Files.deleteIfExists(path);
                    } catch (IOException exception) {
                        throw new java.io.UncheckedIOException(exception);
                    }
                });
            }
        }
    }
}