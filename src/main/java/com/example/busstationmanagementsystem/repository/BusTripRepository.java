package com.example.busstationmanagementsystem.repository;

import com.example.busstationmanagementsystem.model.BusTrip;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.hibernate.Hibernate;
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