package com.example.busstationmanagementsystem.repository;

import com.example.busstationmanagementsystem.model.Bus;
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
public class BusRepository extends InMemoryRepository<Bus, String> {
    private final StorageSelection storageSelection;
    private final ObjectProvider<BusFileRepository> fileRepository;
    private final ObjectProvider<BusMysqlRepository> mysqlRepository;

    public BusRepository(StorageSelection storageSelection,
                         ObjectProvider<BusFileRepository> fileRepository,
                         ObjectProvider<BusMysqlRepository> mysqlRepository) {
        super(Bus::getId);
        this.storageSelection = storageSelection;
        this.fileRepository = fileRepository;
        this.mysqlRepository = mysqlRepository;
    }

    @Override
    public Bus save(Bus bus) {
        return switch (storageSelection.getSelected()) {
            case FILE -> fileRepository.getObject().save(bus);
            case MEMORY -> super.save(bus);
            case MYSQL -> mysqlRepository.getObject().save(bus);
        };
    }

    @Override
    public Optional<Bus> findById(String id) {
        return switch (storageSelection.getSelected()) {
            case FILE -> fileRepository.getObject().findById(id);
            case MEMORY -> super.findById(id);
            case MYSQL -> mysqlRepository.getObject().findById(id);
        };
    }

    @Override
    public List<Bus> findAll() {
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
    public static class BusFileRepository extends InFileRepository<Bus> {
        public BusFileRepository(@Value("${busstation.data-directory:src/main/resources/data}") String dataDirectory) {
            super(Path.of(dataDirectory, "buses.json").toString(), Bus.class, Bus::getId);
        }
    }

    @Repository
    @Lazy
    @Transactional
    public static class BusMysqlRepository implements CrudRepository<Bus, String> {
        @PersistenceContext
        private EntityManager entityManager;

        @Override
        public Bus save(Bus bus) {
            return entityManager.merge(bus);
        }

        @Override
        @Transactional(readOnly = true)
        public Optional<Bus> findById(String id) {
            return Optional.ofNullable(entityManager.find(Bus.class, id));
        }

        @Override
        @Transactional(readOnly = true)
        public List<Bus> findAll() {
            return entityManager.createQuery("select b from Bus b", Bus.class).getResultList();
        }

        @Override
        public boolean deleteById(String id) {
            Bus bus = entityManager.find(Bus.class, id);
            if (bus == null) {
                return false;
            }
            entityManager.remove(bus);
            return true;
        }
    }
}