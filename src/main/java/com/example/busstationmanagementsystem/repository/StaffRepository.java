package com.example.busstationmanagementsystem.repository;

import com.example.busstationmanagementsystem.model.*;
import com.example.busstationmanagementsystem.config.StorageSelection;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.hibernate.Hibernate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.context.annotation.Lazy;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.io.File;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

@Repository
@Primary
public class StaffRepository extends InMemoryRepository<Staff, String> {
    private final StorageSelection storageSelection;
    private final ObjectProvider<StaffFileRepository> fileRepository;
    private final ObjectProvider<StaffMysqlRepository> mysqlRepository;

    public StaffRepository(StorageSelection storageSelection,
                           ObjectProvider<StaffFileRepository> fileRepository,
                           ObjectProvider<StaffMysqlRepository> mysqlRepository) {
        super(Staff::getId);
        this.storageSelection = storageSelection;
        this.fileRepository = fileRepository;
        this.mysqlRepository = mysqlRepository;
    }

    @Override
    public Staff save(Staff staff) {
        return switch (storageSelection.getSelected()) {
            case FILE -> fileRepository.getObject().save(staff);
            case MEMORY -> super.save(staff);
            case MYSQL -> mysqlRepository.getObject().save(staff);
        };
    }

    @Override
    public Optional<Staff> findById(String id) {
        return switch (storageSelection.getSelected()) {
            case FILE -> fileRepository.getObject().findById(id);
            case MEMORY -> super.findById(id);
            case MYSQL -> mysqlRepository.getObject().findById(id);
        };
    }

    @Override
    public List<Staff> findAll() {
        return switch (storageSelection.getSelected()) {
            case FILE -> fileRepository.getObject().findAll();
            case MEMORY -> super.findAll();
            case MYSQL -> mysqlRepository.getObject().findAll();
        };
    }

    @Override
    public boolean deleteById(String id) {
        return switch (storageSelection.getSelected()) {
            case FILE -> fileRepository.getObject().deleteById(id);
            case MEMORY -> super.deleteById(id);
            case MYSQL -> mysqlRepository.getObject().deleteById(id);
        };
    }

    @Repository
    public static class StaffFileRepository implements CrudRepository<Staff, String> {
        private final Map<String, Staff> storage = new ConcurrentHashMap<>();
        private final ObjectMapper objectMapper = new ObjectMapper().registerModule(new JavaTimeModule());
        private final File file;
        private final File assignmentFile;

        public StaffFileRepository(@Value("${busstation.data-directory:src/main/resources/data}") String dataDirectory) {
            Path directory = Path.of(dataDirectory);
            this.file = directory.resolve("staff.json").toFile();
            this.assignmentFile = directory.resolve("duty_assignments.json").toFile();
            loadFromFile();
        }

        private void loadFromFile() {
            try {
                if (file.exists() && file.length() > 0) {
                    for (JsonNode node : objectMapper.readTree(file)) {
                        String type = node.path("type").asText("");
                        JsonNode staffData = node.deepCopy();
                        if (staffData.isObject()) {
                            ((ObjectNode) staffData).remove("type");
                        }
                        Staff staff = switch (type) {
                            case "DRIVER" -> objectMapper.treeToValue(staffData, Driver.class);
                            case "MANAGER" -> objectMapper.treeToValue(staffData, TripManager.class);
                            default -> staffData.has("yearsOfExperience")
                                    ? objectMapper.treeToValue(staffData, Driver.class)
                                    : objectMapper.treeToValue(staffData, TripManager.class);
                        };
                        storage.put(staff.getId(), staff);
                    }
                }
                loadAssignments();
            } catch (IOException exception) {
                throw new UncheckedIOException("Failed to read JSON from " + file, exception);
            }
        }

        private void loadAssignments() throws IOException {
            if (!assignmentFile.exists() || assignmentFile.length() == 0) {
                return;
            }
            List<DutyAssignment> assignments = objectMapper.readValue(
                    assignmentFile, new TypeReference<List<DutyAssignment>>() {
                    });
            storage.values().forEach(staff -> staff.getAssignments().clear());
            for (DutyAssignment assignment : assignments) {
                Staff staff = storage.get(assignment.getStaffId());
                if (staff != null) {
                    staff.getAssignments().removeIf(existing -> assignment.getId().equals(existing.getId()));
                    staff.getAssignments().add(assignment);
                }
            }
        }

        @Override
        public synchronized Staff save(Staff staff) {
            if (staff.getId() == null || staff.getId().isBlank()) {
                throw new IllegalArgumentException("Staff ID cannot be null or empty");
            }
            storage.put(staff.getId(), staff);
            saveFile();
            return staff;
        }

        @Override
        public Optional<Staff> findById(String id) {
            return Optional.ofNullable(storage.get(id));
        }

        @Override
        public List<Staff> findAll() {
            return new ArrayList<>(storage.values());
        }

        @Override
        public synchronized boolean deleteById(String id) {
            if (storage.remove(id) == null) {
                return false;
            }
            saveFile();
            return true;
        }

        private void saveFile() {
            try {
                Path parent = file.toPath().getParent();
                if (parent != null) {
                    Files.createDirectories(parent);
                }
                List<ObjectNode> staffJson = new ArrayList<>();
                for (Staff storedStaff : storage.values()) {
                    ObjectNode node = objectMapper.valueToTree(storedStaff);
                    node.put("type", storedStaff instanceof Driver ? "DRIVER" : "MANAGER");
                    staffJson.add(node);
                }
                objectMapper.writerWithDefaultPrettyPrinter().writeValue(file, staffJson);
            } catch (IOException exception) {
                throw new UncheckedIOException("Failed to write JSON to " + file, exception);
            }
        }
    }

    @Repository
    @Lazy
    @Transactional
    public static class StaffMysqlRepository implements CrudRepository<Staff, String> {
        @PersistenceContext
        private EntityManager entityManager;

        @Override
        public Staff save(Staff entity) {
            return entityManager.merge(entity);
        }

        @Override
        @Transactional(readOnly = true)
        public Optional<Staff> findById(String id) {
            Staff staff = entityManager.find(Staff.class, id);
            if (staff != null) {
                Hibernate.initialize(staff.getAssignments());
            }
            return Optional.ofNullable(staff);
        }

        @Override
        @Transactional(readOnly = true)
        public List<Staff> findAll() {
            return entityManager.createQuery(
                    "select distinct s from Staff s left join fetch s.assignments",
                    Staff.class).getResultList();
        }

        @Override
        public boolean deleteById(String id) {
            Staff entity = entityManager.find(Staff.class, id);
            if (entity == null) {
                return false;
            }
            entityManager.remove(entity);
            return true;
        }
    }
}