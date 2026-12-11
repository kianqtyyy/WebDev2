package com.example.tasktracker;

import com.example.tasktracker.dto.AppointmentResponseDTO;
import com.example.tasktracker.dto.CreateAppointmentRequest;
import com.example.tasktracker.model.Appointment;
import com.example.tasktracker.model.Veterinarian;
import com.example.tasktracker.repository.AppointmentRepository;
import com.example.tasktracker.repository.OwnerRepository;
import com.example.tasktracker.repository.PetRepository;
import com.example.tasktracker.repository.VeterinarianRepository;
import com.example.tasktracker.service.AppointmentService;
import com.example.tasktracker.service.DuplicateAppointmentException;
import com.example.tasktracker.service.OwnerService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.time.LocalDate;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ServiceBusinessRuleUnitTests {

    @Mock private AppointmentRepository appointmentRepository;
    @Mock private PetRepository petRepository;
    @Mock private VeterinarianRepository veterinarianRepository;
    @Mock private OwnerRepository ownerRepository;

    @InjectMocks private AppointmentService appointmentService;
    @InjectMocks private OwnerService ownerService;

    @Test
    void rejectsBookingWhenVetHasNoAvailableSlots() {
        Veterinarian fullVet = new Veterinarian("VET-901", "Dr. Full", "Surgery");
        fullVet.setId(1L);
        fullVet.setAvailableSlots(0);

        when(veterinarianRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(fullVet));

        CreateAppointmentRequest req = new CreateAppointmentRequest();
        req.setPetId(1L);
        req.setVetId(1L);
        req.setAppointmentDate(LocalDate.of(2026, 12, 20));
        req.setReason("Checkup");

        assertThrows(DataIntegrityViolationException.class, () -> appointmentService.bookAppointmentAtomic(req));
        verify(appointmentRepository, never()).saveAndFlush(any());
    }

    @Test
    void rejectsAppointmentCreateWhenPetAlreadyBookedOnDate() {
        LocalDate date = LocalDate.of(2026, 12, 20);
        when(appointmentRepository.existsByPetIdAndAppointmentDate(1L, date)).thenReturn(true);

        CreateAppointmentRequest req = new CreateAppointmentRequest();
        req.setPetId(1L);
        req.setVetId(1L);
        req.setAppointmentDate(date);
        req.setReason("Follow-up");

        assertThrows(DuplicateAppointmentException.class, () -> appointmentService.create(req));
        verify(appointmentRepository, never()).save(any());
    }

    @Test
    void rejectsDeletingOwnerWhoStillHasPets() {
        when(ownerRepository.existsById(1L)).thenReturn(true);
        when(petRepository.existsByOwnerId(1L)).thenReturn(true);

        assertThrows(DataIntegrityViolationException.class, () -> ownerService.delete(1L));
        verify(ownerRepository, never()).deleteById(any());
    }

    @Test
    void capsAppointmentPageSizeAtMax100() {
        when(appointmentRepository.findAll(any(Pageable.class))).thenReturn(Page.<Appointment>empty());

        Page<AppointmentResponseDTO> result = appointmentService.findAll(0, 999, "id", "asc", null);
        assertNotNull(result);

        ArgumentCaptor<Pageable> pageableCaptor = ArgumentCaptor.forClass(Pageable.class);
        verify(appointmentRepository).findAll(pageableCaptor.capture());
        assertEquals(100, pageableCaptor.getValue().getPageSize());
    }
}
