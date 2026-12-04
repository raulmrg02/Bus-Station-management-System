package com.example.busstationmanagementsystem.repository;

import com.example.busstationmanagementsystem.model.Ticket;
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
public class TicketRepository extends InMemoryRepository<Ticket, String> {
    public TicketRepository() {
        super(Ticket::getId);
    }

    @Repository
    @Profile("file")
    public static class TicketFileRepository extends InFileRepository<Ticket> {
        public TicketFileRepository(@Value("${busstation.data-directory:src/main/resources/data}") String dataDirectory) {
            super(Path.of(dataDirectory, "tickets.json").toString(), Ticket.class, Ticket::getId);
        }
    }

    @Repository
    @Profile("mysql")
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