package com.example.busstationmanagementsystem.repository;

import com.example.busstationmanagementsystem.model.Route;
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
public class RouteRepository extends InMemoryRepository<Route, String> {
    public RouteRepository() {
        super(Route::getId);
    }

    @Repository
    @Profile("file")
    public static class RouteFileRepository extends InFileRepository<Route> {
        public RouteFileRepository(@Value("${busstation.data-directory:src/main/resources/data}") String dataDirectory) {
            super(Path.of(dataDirectory, "routes.json").toString(), Route.class, Route::getId);
        }
    }

    @Repository
    @Profile("mysql")
    @Transactional
    public static class RouteMysqlRepository implements CrudRepository<Route, String> {
        @PersistenceContext
        private EntityManager entityManager;

        @Override
        public Route save(Route entity) {
            return entityManager.merge(entity);
        }

        @Override
        @Transactional(readOnly = true)
        public Optional<Route> findById(String id) {
            return Optional.ofNullable(entityManager.find(Route.class, id));
        }

        @Override
        @Transactional(readOnly = true)
        public List<Route> findAll() {
            return entityManager.createQuery("select e from Route e", Route.class).getResultList();
        }

        @Override
        public boolean deleteById(String id) {
            Route entity = entityManager.find(Route.class, id);
            if (entity == null) {
                return false;
            }
            entityManager.remove(entity);
            return true;
        }
    }
}