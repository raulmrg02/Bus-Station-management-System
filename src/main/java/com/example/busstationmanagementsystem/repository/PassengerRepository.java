package com.example.busstationmanagementsystem.repository;

import com.example.busstationmanagementsystem.model.Passenger;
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
public class PassengerRepository extends InMemoryRepository<Passenger, String> {
    private final StorageSelection storageSelection;
    private final ObjectProvider<PassengerFileRepository> fileRepository;
    private final ObjectProvider<PassengerMysqlRepository> mysqlRepository;

    public PassengerRepository(StorageSelection storageSelection,
                               ObjectProvider<PassengerFileRepository> fileRepository,
                               ObjectProvider<PassengerMysqlRepository> mysqlRepository) {
        super(Passenger::getId);
        this.storageSelection = storageSelection;
        this.fileRepository = fileRepository;
        this.mysqlRepository = mysqlRepository;
    }

    @Override
    public Passenger save(Passenger entity) {
        return switch (storageSelection.getSelected()) {
            case FILE -> fileRepository.getObject().save(entity);
            case MEMORY -> super.save(entity);
            case MYSQL -> mysqlRepository.getObject().save(entity);
        };
    }

    @Override
    public Optional<Passenger> findById(String id) {
        return switch (storageSelection.getSelected()) {
            case FILE -> fileRepository.getObject().findById(id);
            case MEMORY -> super.findById(id);
            case MYSQL -> mysqlRepository.getObject().findById(id);
        };
    }

    @Override
    public List<Passenger> findAll() {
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
    public static class PassengerFileRepository extends InFileRepository<Passenger> {
        public PassengerFileRepository(@Value("${busstation.data-directory:src/main/resources/data}") String dataDirectory) {
            super(Path.of(dataDirectory, "passengers.json").toString(), Passenger.class, Passenger::getId);
        }
    }

    @Repository
    @Lazy
    @Transactional
    public static class PassengerMysqlRepository implements CrudRepository<Passenger, String> {
        @PersistenceContext
        private EntityManager entityManager;

        @Override
        public Passenger save(Passenger entity) {
            return entityManager.merge(entity);
        }

        @Override
        @Transactional(readOnly = true)
        public Optional<Passenger> findById(String id) {
            Passenger passenger = entityManager.find(Passenger.class, id);
            if (passenger != null) {
                Hibernate.initialize(passenger.getTickets());
            }
            return Optional.ofNullable(passenger);
        }

        @Override
        @Transactional(readOnly = true)
        public List<Passenger> findAll() {
            return entityManager.createQuery(
                    "select distinct p from Passenger p left join fetch p.tickets",
                    Passenger.class).getResultList();
        }

        @Override
        public boolean deleteById(String id) {
            Passenger entity = entityManager.find(Passenger.class, id);
            if (entity == null) {
                return false;
            }
            entityManager.remove(entity);
            return true;
        }
    }
}