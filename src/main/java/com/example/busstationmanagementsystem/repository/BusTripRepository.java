package com.example.busstationmanagementsystem.repository;

import com.example.busstationmanagementsystem.model.BusTrip;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.nio.file.Path;
import java.util.List;
import java.util.Optional;

@Repository
@Profile("memory")
public class BusTripRepository extends InMemoryRepository<BusTrip, String> {
    public BusTripRepository() {
        super(BusTrip::getId);
    }

    @Repository
    @Profile("file")
    public static class BusTripFileRepository extends InFileRepository<BusTrip> {
        public BusTripFileRepository(@Value("${busstation.data-directory:src/main/resources/data}") String dataDirectory) {
            super(Path.of(dataDirectory, "bus_trips.json").toString(), BusTrip.class, BusTrip::getId);
        }
    }

    @Repository
    @Profile("mysql")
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
            return Optional.ofNullable(entityManager.find(BusTrip.class, id));
        }

        @Override
        @Transactional(readOnly = true)
        public List<BusTrip> findAll() {
            return entityManager.createQuery("select e from BusTrip e", BusTrip.class).getResultList();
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
    }
}