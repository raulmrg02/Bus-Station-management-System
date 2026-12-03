package com.example.busstationmanagementsystem.repository;

import com.example.busstationmanagementsystem.model.Bus;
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
public class BusRepository extends InMemoryRepository<Bus, String> {
    public BusRepository() {
        super(Bus::getId);
    }

    @Repository
    @Profile("file")
    public static class BusFileRepository extends InFileRepository<Bus> {
        public BusFileRepository(@Value("${busstation.data-directory:src/main/resources/data}") String dataDirectory) {
            super(Path.of(dataDirectory, "buses.json").toString(), Bus.class, Bus::getId);
        }
    }

    @Repository
    @Profile("mysql")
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