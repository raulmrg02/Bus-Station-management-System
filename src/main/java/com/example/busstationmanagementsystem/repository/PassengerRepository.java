package com.example.busstationmanagementsystem.repository;

import com.example.busstationmanagementsystem.model.Passenger;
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
public class PassengerRepository extends InMemoryRepository<Passenger, String> {
    public PassengerRepository() {
        super(Passenger::getId);
    }

    @Repository
    @Profile("file")
    public static class PassengerFileRepository extends InFileRepository<Passenger> {
        public PassengerFileRepository(@Value("${busstation.data-directory:src/main/resources/data}") String dataDirectory) {
            super(Path.of(dataDirectory, "passengers.json").toString(), Passenger.class, Passenger::getId);
        }
    }

    @Repository
    @Profile("mysql")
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