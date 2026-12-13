package com.example.busstationmanagementsystem.repository;

import com.example.busstationmanagementsystem.model.BusStation;
import com.example.busstationmanagementsystem.config.StorageSelection;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.context.annotation.Primary;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.nio.file.Path;
import java.util.List;
import java.util.Optional;

@Repository
@Primary
public class BusStationRepository extends InMemoryRepository<BusStation, String> {
    private final StorageSelection storageSelection;
    private final ObjectProvider<BusStationFileRepository> fileRepository;
    private final ObjectProvider<BusStationMysqlRepository> mysqlRepository;

    public BusStationRepository(StorageSelection storageSelection,
                                ObjectProvider<BusStationFileRepository> fileRepository,
                                ObjectProvider<BusStationMysqlRepository> mysqlRepository) {
        super(BusStation::getId);
        this.storageSelection = storageSelection;
        this.fileRepository = fileRepository;
        this.mysqlRepository = mysqlRepository;
    }

    @Override
    public BusStation save(BusStation entity) {
        return switch (storageSelection.getSelected()) {
            case FILE -> fileRepository.getObject().save(entity);
            case MEMORY -> super.save(entity);
            case MYSQL -> mysqlRepository.getObject().save(entity);
        };
    }

    @Override
    public Optional<BusStation> findById(String id) {
        return switch (storageSelection.getSelected()) {
            case FILE -> fileRepository.getObject().findById(id);
            case MEMORY -> super.findById(id);
            case MYSQL -> mysqlRepository.getObject().findById(id);
        };
    }

    @Override
    public List<BusStation> findAll() {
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
    public static class BusStationFileRepository extends InFileRepository<BusStation> {
        public BusStationFileRepository(@Value("${busstation.data-directory:src/main/resources/data}") String dataDirectory) {
            super(Path.of(dataDirectory, "bus_stations.json").toString(), BusStation.class, BusStation::getId);
        }
    }

    @Repository
    @Lazy
    @Transactional
    public static class BusStationMysqlRepository implements CrudRepository<BusStation, String> {
        @PersistenceContext
        private EntityManager entityManager;

        @Override
        public BusStation save(BusStation entity) {
            return entityManager.merge(entity);
        }

        @Override
        @Transactional(readOnly = true)
        public Optional<BusStation> findById(String id) {
            return Optional.ofNullable(entityManager.find(BusStation.class, id));
        }

        @Override
        @Transactional(readOnly = true)
        public List<BusStation> findAll() {
            return entityManager.createQuery("select e from BusStation e", BusStation.class).getResultList();
        }

        @Override
        public boolean deleteById(String id) {
            BusStation entity = entityManager.find(BusStation.class, id);
            if (entity == null) {
                return false;
            }
            entityManager.remove(entity);
            return true;
        }
    }
}