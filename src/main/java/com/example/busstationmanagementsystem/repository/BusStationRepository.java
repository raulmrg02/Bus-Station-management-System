package com.example.busstationmanagementsystem.repository;

import com.example.busstationmanagementsystem.model.BusStation;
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
public class BusStationRepository extends InMemoryRepository<BusStation, String> {
    public BusStationRepository() {
        super(BusStation::getId);
    }

    @Repository
    @Profile("file")
    public static class BusStationFileRepository extends InFileRepository<BusStation> {
        public BusStationFileRepository(@Value("${busstation.data-directory:src/main/resources/data}") String dataDirectory) {
            super(Path.of(dataDirectory, "bus_stations.json").toString(), BusStation.class, BusStation::getId);
        }
    }

    @Repository
    @Profile("mysql")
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