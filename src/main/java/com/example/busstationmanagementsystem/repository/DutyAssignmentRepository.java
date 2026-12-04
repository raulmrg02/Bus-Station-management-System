package com.example.busstationmanagementsystem.repository;

import com.example.busstationmanagementsystem.model.DutyAssignment;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.nio.file.Path;
import java.util.Optional;
import java.util.List;

@Repository
@Profile("memory")
public class DutyAssignmentRepository extends InMemoryRepository<DutyAssignment, String> {
    public DutyAssignmentRepository() {
        super(DutyAssignment::getId);
    }

    public List<DutyAssignment> findByStaffId(String staffId) {
        return findAll().stream()
                .filter(a -> staffId.equals(a.getStaffId()))
                .toList();
    }

    @Repository
    @Profile("file")
    public static class DutyAssignmentFileRepository extends InFileRepository<DutyAssignment> {
        public DutyAssignmentFileRepository(@Value("${busstation.data-directory:src/main/resources/data}") String dataDirectory) {
            super(Path.of(dataDirectory, "duty_assignments.json").toString(), DutyAssignment.class, DutyAssignment::getId);
        }
    }

    @Repository
    @Profile("mysql")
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