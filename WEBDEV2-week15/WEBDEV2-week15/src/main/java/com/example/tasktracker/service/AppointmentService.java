package com.example.tasktracker.service;

import com.example.tasktracker.dto.AppointmentResponseDTO;
import com.example.tasktracker.dto.CreateAppointmentRequest;
import com.example.tasktracker.dto.UpdateAppointmentRequest;
import com.example.tasktracker.exception.ResourceNotFoundException;
import com.example.tasktracker.model.Appointment;
import com.example.tasktracker.model.Pet;
import com.example.tasktracker.model.Veterinarian;
import com.example.tasktracker.repository.AppointmentRepository;
import com.example.tasktracker.repository.PetRepository;
import com.example.tasktracker.repository.VeterinarianRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.util.Set;

@Service
public class AppointmentService {

    private static final int MAX_PAGE_SIZE = 100;
    private static final Set<String> ALLOWED_SORT_FIELDS = Set.of("id", "appointmentDate", "status", "reason");

    private final AppointmentRepository appointmentRepository;
    private final PetRepository petRepository;
    private final VeterinarianRepository veterinarianRepository;

    public AppointmentService(
            AppointmentRepository appointmentRepository,
            PetRepository petRepository,
            VeterinarianRepository veterinarianRepository) {
        this.appointmentRepository = appointmentRepository;
        this.petRepository = petRepository;
        this.veterinarianRepository = veterinarianRepository;
    }

    public AppointmentResponseDTO toDTO(Appointment entity) {
        return new AppointmentResponseDTO(
                entity.getId(),
                entity.getPet().getId(),
                entity.getPet().getName(),
                entity.getVeterinarian().getId(),
                entity.getVeterinarian().getFullName(),
                entity.getAppointmentDate(),
                entity.getReason(),
                entity.getStatus()
        );
    }

    @Transactional(readOnly = true)
    public Page<AppointmentResponseDTO> findAll(int page, int size, String sort, String direction, String status) {
        int safePage = Math.max(0, page);
        int cappedSize = Math.max(1, Math.min(size, MAX_PAGE_SIZE));
        String sortField = ALLOWED_SORT_FIELDS.contains(sort) ? sort : "id";
        Sort.Direction sortDir = "desc".equalsIgnoreCase(direction) ? Sort.Direction.DESC : Sort.Direction.ASC;
        Pageable pageable = PageRequest.of(safePage, cappedSize, Sort.by(sortDir, sortField));

        Page<Appointment> result = (status != null && !status.isBlank())
                ? appointmentRepository.findByStatusIgnoreCase(status.trim(), pageable)
                : appointmentRepository.findAll(pageable);

        return result.map(this::toDTO);
    }

    @Transactional(readOnly = true)
    public AppointmentResponseDTO findById(Long id) {
        Appointment appointment = appointmentRepository.findByIdWithDetails(id)
                .orElseThrow(() -> new ResourceNotFoundException("Appointment with ID " + id + " not found"));
        return toDTO(appointment);
    }

    @PreAuthorize("hasRole('MANAGER')")
    @Transactional
    public AppointmentResponseDTO create(CreateAppointmentRequest request) {
        if (appointmentRepository.existsByPetIdAndAppointmentDate(request.getPetId(), request.getAppointmentDate())) {
            throw new DuplicateAppointmentException(
                    "Pet ID " + request.getPetId() + " already has an appointment on " + request.getAppointmentDate());
        }

        Pet pet = petRepository.findById(request.getPetId())
                .orElseThrow(() -> new ResourceNotFoundException("Pet with ID " + request.getPetId() + " not found"));
        Veterinarian vet = veterinarianRepository.findById(request.getVetId())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Veterinarian with ID " + request.getVetId() + " not found"));

        String status = (request.getStatus() == null || request.getStatus().isBlank())
                ? "SCHEDULED"
                : request.getStatus().trim();

        Appointment appointment = new Appointment(
                pet,
                vet,
                request.getAppointmentDate(),
                request.getReason().trim(),
                status
        );
        return toDTO(appointmentRepository.save(appointment));
    }

    @PreAuthorize("hasRole('MANAGER')")
    @Transactional
    public AppointmentResponseDTO bookAppointmentAtomic(CreateAppointmentRequest request) {
        Veterinarian vet = veterinarianRepository.findByIdForUpdate(request.getVetId())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Veterinarian with ID " + request.getVetId() + " not found"));
        if (vet.getAvailableSlots() <= 0) {
            throw new DataIntegrityViolationException(
                    "No available booking slots remaining for " + vet.getFullName());
        }

        Pet pet = petRepository.findById(request.getPetId())
                .orElseThrow(() -> new ResourceNotFoundException("Pet with ID " + request.getPetId() + " not found"));

        // Write 1 & 2: reserve veterinarian slot and increment pet visit count inside same transaction
        vet.setAvailableSlots(vet.getAvailableSlots() - 1);
        veterinarianRepository.saveAndFlush(vet);

        pet.setVisitCount(pet.getVisitCount() + 1);
        petRepository.saveAndFlush(pet);

        // Write 3: insert appointment (unique uk_pet_appointment_date triggers rollback of Writes 1 & 2 on conflict)
        String status = (request.getStatus() == null || request.getStatus().isBlank())
                ? "SCHEDULED"
                : request.getStatus().trim();
        Appointment appointment = new Appointment(
                pet,
                vet,
                request.getAppointmentDate(),
                request.getReason().trim(),
                status
        );
        return toDTO(appointmentRepository.saveAndFlush(appointment));
    }

    @PreAuthorize("hasRole('MANAGER')")
    @Transactional
    public AppointmentResponseDTO replace(Long id, UpdateAppointmentRequest request) {
        Appointment existing = appointmentRepository.findByIdWithDetails(id)
                .orElseThrow(() -> new ResourceNotFoundException("Appointment with ID " + id + " not found"));

        if (request.getPetId() == null || request.getVetId() == null
                || request.getAppointmentDate() == null
                || request.getReason() == null || request.getReason().isBlank()
                || request.getStatus() == null || request.getStatus().isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "PUT requires petId, vetId, appointmentDate, reason, and status");
        }
        if (appointmentRepository.existsByPetIdAndAppointmentDateAndIdNot(
                request.getPetId(), request.getAppointmentDate(), id)) {
            throw new DuplicateAppointmentException(
                    "Pet ID " + request.getPetId() + " already has an appointment on " + request.getAppointmentDate());
        }

        Pet pet = petRepository.findById(request.getPetId())
                .orElseThrow(() -> new ResourceNotFoundException("Pet with ID " + request.getPetId() + " not found"));
        Veterinarian vet = veterinarianRepository.findById(request.getVetId())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Veterinarian with ID " + request.getVetId() + " not found"));

        existing.setPet(pet);
        existing.setVeterinarian(vet);
        existing.setAppointmentDate(request.getAppointmentDate());
        existing.setReason(request.getReason().trim());
        existing.setStatus(request.getStatus().trim());
        return toDTO(appointmentRepository.save(existing));
    }

    @PreAuthorize("hasRole('MANAGER')")
    @Transactional
    public AppointmentResponseDTO patch(Long id, UpdateAppointmentRequest request) {
        Appointment existing = appointmentRepository.findByIdWithDetails(id)
                .orElseThrow(() -> new ResourceNotFoundException("Appointment with ID " + id + " not found"));

        Long targetPetId = request.getPetId() != null ? request.getPetId() : existing.getPet().getId();
        LocalDate targetDate = request.getAppointmentDate() != null
                ? request.getAppointmentDate()
                : existing.getAppointmentDate();

        if ((request.getPetId() != null || request.getAppointmentDate() != null)
                && appointmentRepository.existsByPetIdAndAppointmentDateAndIdNot(targetPetId, targetDate, id)) {
            throw new DuplicateAppointmentException(
                    "Pet ID " + targetPetId + " already has an appointment on " + targetDate);
        }

        if (request.getPetId() != null) {
            Pet pet = petRepository.findById(request.getPetId())
                    .orElseThrow(() -> new ResourceNotFoundException(
                            "Pet with ID " + request.getPetId() + " not found"));
            existing.setPet(pet);
        }
        if (request.getVetId() != null) {
            Veterinarian vet = veterinarianRepository.findById(request.getVetId())
                    .orElseThrow(() -> new ResourceNotFoundException(
                            "Veterinarian with ID " + request.getVetId() + " not found"));
            existing.setVeterinarian(vet);
        }
        if (request.getAppointmentDate() != null) {
            existing.setAppointmentDate(request.getAppointmentDate());
        }
        if (request.getReason() != null) {
            if (request.getReason().isBlank()) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "reason must not be blank");
            }
            existing.setReason(request.getReason().trim());
        }
        if (request.getStatus() != null) {
            if (request.getStatus().isBlank()) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "status must not be blank");
            }
            existing.setStatus(request.getStatus().trim());
        }

        return toDTO(appointmentRepository.save(existing));
    }

    @PreAuthorize("hasRole('MANAGER')")
    @Transactional
    public void delete(Long id) {
        if (!appointmentRepository.existsById(id)) {
            throw new ResourceNotFoundException("Appointment with ID " + id + " not found");
        }
        appointmentRepository.deleteById(id);
    }
}
