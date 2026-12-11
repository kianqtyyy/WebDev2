package com.example.tasktracker.runner;

import com.example.tasktracker.model.Pet;
import com.example.tasktracker.repository.PetRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class PetDataSeeder implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(PetDataSeeder.class);

    private final PetRepository petRepository;

    public PetDataSeeder(PetRepository petRepository) {
        this.petRepository = petRepository;
    }

    @Override
    public void run(String... args) {
        if (petRepository.count() == 0) {
            petRepository.saveAll(List.of(
                    new Pet("MC-1001", "Buddy", "Dog", "Golden Retriever"),
                    new Pet("MC-1002", "Mochi", "Cat", "Siamese"),
                    new Pet("MC-1003", "Bruno", "Dog", "Beagle")
            ));
            log.info("Seeded initial clinic pets: count={}", petRepository.count());
        }
    }
}
