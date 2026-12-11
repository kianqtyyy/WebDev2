package com.example.tasktracker;

import com.example.tasktracker.dto.AppointmentResponseDTO;
import com.example.tasktracker.dto.CreateAppointmentRequest;
import com.example.tasktracker.model.Pet;
import com.example.tasktracker.model.Veterinarian;
import com.example.tasktracker.repository.AppointmentRepository;
import com.example.tasktracker.repository.PetRepository;
import com.example.tasktracker.repository.VeterinarianRepository;
import com.example.tasktracker.service.AppointmentService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.test.context.support.WithMockUser;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
class MySqlTransactionIntegrationTests {

    @Autowired private AppointmentService appointmentService;
    @Autowired private AppointmentRepository appointmentRepository;
    @Autowired private VeterinarianRepository veterinarianRepository;
    @Autowired private PetRepository petRepository;

    @BeforeEach
    void clearAppointments() {
        appointmentRepository.deleteAll();
    }

    // Intentionally NOT annotated @Transactional so the test crosses the real Spring service proxy boundary.
    @Test
    @WithMockUser(username = "clinic_manager", roles = "MANAGER")
    void commitsVetSlotPetVisitAndAppointmentTogetherInMySql() {
        Pet pet = petRepository.findAll().get(0);
        Veterinarian vet = veterinarianRepository.findAll().get(0);
        int slotsBefore = vet.getAvailableSlots();
        int visitsBefore = pet.getVisitCount();

        CreateAppointmentRequest req = new CreateAppointmentRequest();
        req.setPetId(pet.getId());
        req.setVetId(vet.getId());
        req.setAppointmentDate(LocalDate.of(2026, 12, 31));
        req.setReason("Year-End Wellness Check");

        AppointmentResponseDTO created = appointmentService.bookAppointmentAtomic(req);
        assertNotNull(created.getId());

        Veterinarian vetAfter = veterinarianRepository.findById(vet.getId()).orElseThrow();
        Pet petAfter = petRepository.findById(pet.getId()).orElseThrow();
        assertEquals(slotsBefore - 1, vetAfter.getAvailableSlots());
        assertEquals(visitsBefore + 1, petAfter.getVisitCount());
        assertTrue(appointmentRepository.findById(created.getId()).isPresent());
    }

    // Intentionally NOT annotated @Transactional so post-write rollback is observed from independent connections.
    @Test
    @WithMockUser(username = "clinic_manager", roles = "MANAGER")
    void rollsBackVetSlotAndPetVisitWhenAppointmentInsertFailsPostWrite() {
        Pet pet = petRepository.findAll().get(0);
        Veterinarian vet = veterinarianRepository.findAll().get(0);

        LocalDate conflictDate = LocalDate.of(2026, 12, 24);
        CreateAppointmentRequest initialReq = new CreateAppointmentRequest();
        initialReq.setPetId(pet.getId());
        initialReq.setVetId(vet.getId());
        initialReq.setAppointmentDate(conflictDate);
        initialReq.setReason("Initial Appointment");
        appointmentService.bookAppointmentAtomic(initialReq);

        int slotsBeforeConflict = veterinarianRepository.findById(vet.getId()).orElseThrow().getAvailableSlots();
        int visitsBeforeConflict = petRepository.findById(pet.getId()).orElseThrow().getVisitCount();
        long apptCountBeforeConflict = appointmentRepository.count();

        CreateAppointmentRequest failingReq = new CreateAppointmentRequest();
        failingReq.setPetId(pet.getId());
        failingReq.setVetId(vet.getId());
        failingReq.setAppointmentDate(conflictDate);
        failingReq.setReason("Conflicting Second Booking");

        // Writes 1 & 2 (vet slot decrement + pet visit increment) flush inside transaction,
        // then Write 3 triggers uk_pet_appointment_date violation -> full rollback.
        assertThrows(DataIntegrityViolationException.class, () -> appointmentService.bookAppointmentAtomic(failingReq));

        assertEquals(slotsBeforeConflict, veterinarianRepository.findById(vet.getId()).orElseThrow().getAvailableSlots());
        assertEquals(visitsBeforeConflict, petRepository.findById(pet.getId()).orElseThrow().getVisitCount());
        assertEquals(apptCountBeforeConflict, appointmentRepository.count());
    }
}
