package com.example.busstationmanagementsystem.repository;

import com.example.busstationmanagementsystem.model.BusTrip;
import com.example.busstationmanagementsystem.config.StorageSelection;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.hibernate.Hibernate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.context.annotation.Lazy;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.nio.file.Path;
import java.util.List;
import java.util.Optional;

@Repository
@Primary
public class BusTripRepository extends InMemoryRepository<BusTrip, String> {
    private final StorageSelection storageSelection;
    private final ObjectProvider<BusTripFileRepository> fileRepository;
    private final ObjectProvider<BusTripMysqlRepository> mysqlRepository;

    public BusTripRepository(StorageSelection storageSelection,
                             ObjectProvider<BusTripFileRepository> fileRepository,
                             ObjectProvider<BusTripMysqlRepository> mysqlRepository) {
        super(BusTrip::getId);
        this.storageSelection = storageSelection;
        this.fileRepository = fileRepository;
        this.mysqlRepository = mysqlRepository;
    }

    @Override
    public BusTrip save(BusTrip entity) {
        return switch (storageSelection.getSelected()) {
            case FILE -> fileRepository.getObject().save(entity);
            case MEMORY -> super.save(entity);
            case MYSQL -> mysqlRepository.getObject().save(entity);
        };
    }

    @Override
    public Optional<BusTrip> findById(String id) {
        return switch (storageSelection.getSelected()) {
            case FILE -> fileRepository.getObject().findById(id);
            case MEMORY -> super.findById(id);
            case MYSQL -> mysqlRepository.getObject().findById(id);
        };
    }

    @Override
    public List<BusTrip> findAll() {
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
    public static class BusTripFileRepository extends InFileRepository<BusTrip> {
        public BusTripFileRepository(@Value("${busstation.data-directory:src/main/resources/data}") String dataDirectory) {
            super(Path.of(dataDirectory, "bus_trips.json").toString(), BusTrip.class, BusTrip::getId);
        }
    }

    @Repository
    @Lazy
    @Transactional
    public static class BusTripMysqlRepository implements CrudRepository<BusTrip, String> {
        @PersistenceContext
        private EntityManager entityManager;

        @Override
        public BusTrip save(BusTrip entity) {
            return entityManager.merge(entity);
        }

        @Override
        @Transactional(readOnly = true)
        public Optional<BusTrip> findById(String id) {
            BusTrip trip = entityManager.find(BusTrip.class, id);
            initializeCollections(trip);
            return Optional.ofNullable(trip);
        }

        @Override
        @Transactional(readOnly = true)
        public List<BusTrip> findAll() {
            List<BusTrip> trips = entityManager.createQuery("select e from BusTrip e", BusTrip.class).getResultList();
            trips.forEach(BusTripMysqlRepository::initializeCollections);
            return trips;
        }

        @Override
        public boolean deleteById(String id) {
            BusTrip entity = entityManager.find(BusTrip.class, id);
            if (entity == null) {
                return false;
            }
            entityManager.remove(entity);
            return true;
        }

        private static void initializeCollections(BusTrip trip) {
            if (trip != null) {
                Hibernate.initialize(trip.getTickets());
                Hibernate.initialize(trip.getAssignments());
            }
        }
    }
}