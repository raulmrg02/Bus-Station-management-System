package com.example.busstationmanagementsystem.repository;

import com.example.busstationmanagementsystem.model.Route;
import com.example.busstationmanagementsystem.config.StorageSelection;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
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
public class RouteRepository extends InMemoryRepository<Route, String> {
    private final StorageSelection storageSelection;
    private final ObjectProvider<RouteFileRepository> fileRepository;
    private final ObjectProvider<RouteMysqlRepository> mysqlRepository;

    public RouteRepository(StorageSelection storageSelection,
                           ObjectProvider<RouteFileRepository> fileRepository,
                           ObjectProvider<RouteMysqlRepository> mysqlRepository) {
        super(Route::getId);
        this.storageSelection = storageSelection;
        this.fileRepository = fileRepository;
        this.mysqlRepository = mysqlRepository;
    }

    @Override
    public Route save(Route entity) {
        return switch (storageSelection.getSelected()) {
            case FILE -> fileRepository.getObject().save(entity);
            case MEMORY -> super.save(entity);
            case MYSQL -> mysqlRepository.getObject().save(entity);
        };
    }

    @Override
    public Optional<Route> findById(String id) {
        return switch (storageSelection.getSelected()) {
            case FILE -> fileRepository.getObject().findById(id);
            case MEMORY -> super.findById(id);
            case MYSQL -> mysqlRepository.getObject().findById(id);
        };
    }

    @Override
    public List<Route> findAll() {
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
    public static class RouteFileRepository extends InFileRepository<Route> {
        public RouteFileRepository(@Value("${busstation.data-directory:src/main/resources/data}") String dataDirectory) {
            super(Path.of(dataDirectory, "routes.json").toString(), Route.class, Route::getId);
        }
    }

    @Repository
    @Lazy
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
            return entityManager.createQuery(
                            "select distinct r from Route r " +
                                    "left join fetch r.origin " +
                                    "left join fetch r.destination " +
                                    "left join fetch r.trips " +
                                    "where r.id = :id",
                            Route.class)
                    .setParameter("id", id)
                    .getResultStream()
                    .findFirst();
        }

        @Override
        @Transactional(readOnly = true)
        public List<Route> findAll() {
            return entityManager.createQuery(
                    "select distinct r from Route r " +
                            "left join fetch r.origin " +
                            "left join fetch r.destination " +
                            "left join fetch r.trips",
                    Route.class).getResultList();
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