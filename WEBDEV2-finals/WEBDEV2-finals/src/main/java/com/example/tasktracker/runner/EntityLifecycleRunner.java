package com.example.tasktracker.runner;

import com.example.tasktracker.model.User;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.LocalDateTime;

@Component
@ConditionalOnProperty(name = "app.lifecycle-demo.enabled", havingValue = "true")
public class EntityLifecycleRunner implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(EntityLifecycleRunner.class);

    @PersistenceContext
    private EntityManager entityManager;

    private final TransactionTemplate transactionTemplate;

    public EntityLifecycleRunner(TransactionTemplate transactionTemplate) {
        this.transactionTemplate = transactionTemplate;
    }

    @Override
    public void run(String... args) {
        transactionTemplate.executeWithoutResult(status -> {
            // 1. Transient state
            User user = new User("kianqtyyy", "kiandaveigh.estigoy@lorma.edu", LocalDateTime.now());
            log.info("1. Transient User created: username={}, email={}, managed={}",
                    user.getUsername(), user.getEmail(), entityManager.contains(user));

            // 2. Managed state
            entityManager.persist(user);
            entityManager.flush();
            log.info("2. Managed User persisted: id={}, email={}, managed={}",
                    user.getId(), user.getEmail(), entityManager.contains(user));

            // 3. Detached state
            entityManager.detach(user);
            log.info("3. Detached User: id={}, managed={}",
                    user.getId(), entityManager.contains(user));

            // 4. Modify email while detached
            user.setEmail("detached.change@lorma.edu");
            log.info("4. Modified detached User email in memory to: {}", user.getEmail());

            // 5. Intentionally do NOT call entityManager.merge(user)
            log.info("5. Skipping merge(); detached email change will NOT be persisted.");
        });
    }
}
