package com.example.tasktracker.runner;

import com.example.tasktracker.model.*;
import com.example.tasktracker.repository.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Component
@ConditionalOnProperty(name = "app.seed.enabled", havingValue = "true", matchIfMissing = true)
public class PetDataSeeder implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(PetDataSeeder.class);

    private final OwnerRepository ownerRepository;
    private final PetRepository petRepository;
    private final VeterinarianRepository veterinarianRepository;
    private final AppointmentRepository appointmentRepository;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    @Value("${app.seed.manager-password:ManagerLocal#2026}")
    private String managerSeedPassword;

    @Value("${app.seed.reader-password:ReaderLocal#2026}")
    private String readerSeedPassword;

    public PetDataSeeder(
            OwnerRepository ownerRepository,
            PetRepository petRepository,
            VeterinarianRepository veterinarianRepository,
            AppointmentRepository appointmentRepository,
            UserRepository userRepository,
            PasswordEncoder passwordEncoder) {
        this.ownerRepository = ownerRepository;
        this.petRepository = petRepository;
        this.veterinarianRepository = veterinarianRepository;
        this.appointmentRepository = appointmentRepository;
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public void run(String... args) {
        seedAccountIfMissing("clinic_manager", "manager@vetclinic.local", managerSeedPassword, "ROLE_MANAGER");
        seedAccountIfMissing("clinic_reader", "reader@vetclinic.local", readerSeedPassword, "ROLE_READER");

        if (ownerRepository.count() == 0 && petRepository.count() == 0) {
            Owner owner1 = new Owner("Maria Santos", "maria.santos@example.com", "09171112233");
            Owner owner2 = new Owner("Carlo Mendoza", "carlo.mendoza@example.com", "09184445566");
            Owner owner3 = new Owner("Liza Gomez", "liza.gomez@example.com", "09197778899");

            owner1.addPet(new Pet("MC-1001", "Buddy", "Dog", "Golden Retriever"));
            owner2.addPet(new Pet("MC-1002", "Mochi", "Cat", "Siamese"));
            owner3.addPet(new Pet("MC-1003", "Bruno", "Dog", "Beagle"));

            ownerRepository.saveAll(List.of(owner1, owner2, owner3));
            log.info("Seeded clinic owners and pets: owners={}, pets={}", ownerRepository.count(), petRepository.count());
        } else if (petRepository.count() == 0) {
            petRepository.saveAll(List.of(
                    new Pet("MC-1001", "Buddy", "Dog", "Golden Retriever"),
                    new Pet("MC-1002", "Mochi", "Cat", "Siamese"),
                    new Pet("MC-1003", "Bruno", "Dog", "Beagle")
            ));
        }

        if (veterinarianRepository.count() == 0) {
            veterinarianRepository.saveAll(List.of(
                    new Veterinarian("VET-101", "Dr. Elena Ramos", "Small Animals"),
                    new Veterinarian("VET-102", "Dr. Marco Silva", "Surgery & Diagnostics"),
                    new Veterinarian("VET-103", "Dr. Nina Velasco", "Preventive Care")
            ));
            log.info("Seeded clinic veterinarians: count={}", veterinarianRepository.count());
        }

        if (appointmentRepository.count() == 0) {
            List<Pet> pets = petRepository.findAll();
            List<Veterinarian> vets = veterinarianRepository.findAll();
            if (pets.size() >= 3 && vets.size() >= 2) {
                appointmentRepository.saveAll(List.of(
                        new Appointment(pets.get(0), vets.get(0), LocalDate.of(2026, 11, 20), "Annual Vaccination", "SCHEDULED"),
                        new Appointment(pets.get(1), vets.get(1), LocalDate.of(2026, 11, 21), "Dental Checkup", "CONFIRMED"),
                        new Appointment(pets.get(2), vets.get(0), LocalDate.of(2026, 11, 22), "Skin Allergy Follow-up", "COMPLETED")
                ));
                log.info("Seeded clinic appointments: count={}", appointmentRepository.count());
            }
        }
    }

    private void seedAccountIfMissing(String username, String email, String rawPassword, String role) {
        if (userRepository.findByUsername(username).isEmpty()) {
            User account = new User(username, email, passwordEncoder.encode(rawPassword), role, LocalDateTime.now());
            userRepository.save(account);
            log.info("Provisioned local security account: username={}, role={}", username, role);
        }
    }
}
