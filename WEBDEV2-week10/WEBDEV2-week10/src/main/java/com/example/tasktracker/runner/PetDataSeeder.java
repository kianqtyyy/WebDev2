package com.example.tasktracker.runner;

import com.example.tasktracker.model.Pet;
import com.example.tasktracker.model.Veterinarian;
import com.example.tasktracker.repository.PetRepository;
import com.example.tasktracker.repository.VeterinarianRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class PetDataSeeder implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(PetDataSeeder.class);

    private final PetRepository petRepository;
    private final VeterinarianRepository veterinarianRepository;

    public PetDataSeeder(PetRepository petRepository, VeterinarianRepository veterinarianRepository) {
        this.petRepository = petRepository;
        this.veterinarianRepository = veterinarianRepository;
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
        if (veterinarianRepository.count() == 0) {
            veterinarianRepository.saveAll(List.of(
                    new Veterinarian("VET-101", "Dr. Elena Ramos", "Small Animals"),
                    new Veterinarian("VET-102", "Dr. Marco Silva", "Surgery & Diagnostics")
            ));
            log.info("Seeded initial clinic veterinarians: count={}", veterinarianRepository.count());
        }
    }
}
