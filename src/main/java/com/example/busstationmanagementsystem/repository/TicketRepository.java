package com.example.busstationmanagementsystem.repository;

import com.example.busstationmanagementsystem.model.Ticket;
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
public class TicketRepository extends InMemoryRepository<Ticket, String> {
    private final StorageSelection storageSelection;
    private final ObjectProvider<TicketFileRepository> fileRepository;
    private final ObjectProvider<TicketMysqlRepository> mysqlRepository;

    public TicketRepository(StorageSelection storageSelection,
                            ObjectProvider<TicketFileRepository> fileRepository,
                            ObjectProvider<TicketMysqlRepository> mysqlRepository) {
        super(Ticket::getId);
        this.storageSelection = storageSelection;
        this.fileRepository = fileRepository;
        this.mysqlRepository = mysqlRepository;
    }

    @Override
    public Ticket save(Ticket entity) {
        return switch (storageSelection.getSelected()) {
            case FILE -> fileRepository.getObject().save(entity);
            case MEMORY -> super.save(entity);
            case MYSQL -> mysqlRepository.getObject().save(entity);
        };
    }

    @Override
    public Optional<Ticket> findById(String id) {
        return switch (storageSelection.getSelected()) {
            case FILE -> fileRepository.getObject().findById(id);
            case MEMORY -> super.findById(id);
            case MYSQL -> mysqlRepository.getObject().findById(id);
        };
    }

    @Override
    public List<Ticket> findAll() {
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
    public static class TicketFileRepository extends InFileRepository<Ticket> {
        public TicketFileRepository(@Value("${busstation.data-directory:src/main/resources/data}") String dataDirectory) {
            super(Path.of(dataDirectory, "tickets.json").toString(), Ticket.class, Ticket::getId);
        }
    }

    @Repository
    @Lazy
    @Transactional
    public static class TicketMysqlRepository implements CrudRepository<Ticket, String> {
        @PersistenceContext
        private EntityManager entityManager;

        @Override
        public Ticket save(Ticket entity) {
            return entityManager.merge(entity);
        }

        @Override
        @Transactional(readOnly = true)
        public Optional<Ticket> findById(String id) {
            return Optional.ofNullable(entityManager.find(Ticket.class, id));
        }

        @Override
        @Transactional(readOnly = true)
        public List<Ticket> findAll() {
            return entityManager.createQuery("select e from Ticket e", Ticket.class).getResultList();
        }

        @Override
        public boolean deleteById(String id) {
            Ticket entity = entityManager.find(Ticket.class, id);
            if (entity == null) {
                return false;
            }
            entityManager.remove(entity);
            return true;
        }
    }
}