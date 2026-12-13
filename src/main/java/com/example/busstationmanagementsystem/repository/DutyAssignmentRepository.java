package com.example.busstationmanagementsystem.repository;

import com.example.busstationmanagementsystem.model.DutyAssignment;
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
import java.util.Optional;
import java.util.List;

@Repository
@Primary
public class DutyAssignmentRepository extends InMemoryRepository<DutyAssignment, String> {
    private final StorageSelection storageSelection;
    private final ObjectProvider<DutyAssignmentFileRepository> fileRepository;
    private final ObjectProvider<DutyAssignmentMysqlRepository> mysqlRepository;

    public DutyAssignmentRepository(StorageSelection storageSelection,
                                    ObjectProvider<DutyAssignmentFileRepository> fileRepository,
                                    ObjectProvider<DutyAssignmentMysqlRepository> mysqlRepository) {
        super(DutyAssignment::getId);
        this.storageSelection = storageSelection;
        this.fileRepository = fileRepository;
        this.mysqlRepository = mysqlRepository;
    }

    @Override
    public DutyAssignment save(DutyAssignment entity) {
        return switch (storageSelection.getSelected()) {
            case FILE -> fileRepository.getObject().save(entity);
            case MEMORY -> super.save(entity);
            case MYSQL -> mysqlRepository.getObject().save(entity);
        };
    }

    @Override
    public Optional<DutyAssignment> findById(String id) {
        return switch (storageSelection.getSelected()) {
            case FILE -> fileRepository.getObject().findById(id);
            case MEMORY -> super.findById(id);
            case MYSQL -> mysqlRepository.getObject().findById(id);
        };
    }

    @Override
    public List<DutyAssignment> findAll() {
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

    public List<DutyAssignment> findByStaffId(String staffId) {
        return findAll().stream()
                .filter(a -> staffId.equals(a.getStaffId()))
                .toList();
    }

    @Repository
    public static class DutyAssignmentFileRepository extends InFileRepository<DutyAssignment> {
        public DutyAssignmentFileRepository(@Value("${busstation.data-directory:src/main/resources/data}") String dataDirectory) {
            super(Path.of(dataDirectory, "duty_assignments.json").toString(), DutyAssignment.class, DutyAssignment::getId);
        }
    }

    @Repository
    @Lazy
    @Transactional
    public static class DutyAssignmentMysqlRepository implements CrudRepository<DutyAssignment, String> {
        @PersistenceContext
        private EntityManager entityManager;

        @Override
        public DutyAssignment save(DutyAssignment entity) {
            return entityManager.merge(entity);
        }

        @Override
        @Transactional(readOnly = true)
        public Optional<DutyAssignment> findById(String id) {
            return Optional.ofNullable(entityManager.find(DutyAssignment.class, id));
        }

        @Override
        @Transactional(readOnly = true)
        public List<DutyAssignment> findAll() {
            return entityManager.createQuery("select e from DutyAssignment e", DutyAssignment.class).getResultList();
        }

        @Override
        public boolean deleteById(String id) {
            DutyAssignment entity = entityManager.find(DutyAssignment.class, id);
            if (entity == null) {
                return false;
            }
            entityManager.remove(entity);
            return true;
        }
    }
}