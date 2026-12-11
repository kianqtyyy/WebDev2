package com.example.tasktracker.service;

import com.example.tasktracker.dto.AppointmentResponseDTO;
import com.example.tasktracker.dto.CreateAppointmentRequest;
import com.example.tasktracker.dto.UpdateAppointmentRequest;
import com.example.tasktracker.model.Appointment;
import com.example.tasktracker.model.Pet;
import com.example.tasktracker.model.Veterinarian;
import com.example.tasktracker.repository.AppointmentRepository;
import com.example.tasktracker.repository.PetRepository;
import com.example.tasktracker.repository.VeterinarianRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Service
public class AppointmentService {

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
    public List<AppointmentResponseDTO> findAll() {
        return appointmentRepository.findAllWithDetails().stream()
                .map(this::toDTO)
                .toList();
    }

    @Transactional(readOnly = true)
    public Optional<AppointmentResponseDTO> findById(Long id) {
        return appointmentRepository.findByIdWithDetails(id).map(this::toDTO);
    }

    @Transactional
    public AppointmentResponseDTO create(CreateAppointmentRequest request) {
        if (appointmentRepository.existsByPetIdAndAppointmentDate(request.getPetId(), request.getAppointmentDate())) {
            throw new DuplicateAppointmentException(
                    "Pet ID " + request.getPetId() + " already has an appointment on " + request.getAppointmentDate());
        }

        Pet pet = petRepository.findById(request.getPetId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Pet with ID " + request.getPetId() + " not found"));
        Veterinarian vet = veterinarianRepository.findById(request.getVetId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Veterinarian with ID " + request.getVetId() + " not found"));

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

    @Transactional
    public Optional<AppointmentResponseDTO> replace(Long id, UpdateAppointmentRequest request) {
        Optional<Appointment> existingOpt = appointmentRepository.findByIdWithDetails(id);
        if (existingOpt.isEmpty()) {
            return Optional.empty();
        }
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
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Pet with ID " + request.getPetId() + " not found"));
        Veterinarian vet = veterinarianRepository.findById(request.getVetId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Veterinarian with ID " + request.getVetId() + " not found"));

        Appointment existing = existingOpt.get();
        existing.setPet(pet);
        existing.setVeterinarian(vet);
        existing.setAppointmentDate(request.getAppointmentDate());
        existing.setReason(request.getReason().trim());
        existing.setStatus(request.getStatus().trim());
        return Optional.of(toDTO(appointmentRepository.save(existing)));
    }

    @Transactional
    public Optional<AppointmentResponseDTO> patch(Long id, UpdateAppointmentRequest request) {
        Optional<Appointment> existingOpt = appointmentRepository.findByIdWithDetails(id);
        if (existingOpt.isEmpty()) {
            return Optional.empty();
        }

        Appointment existing = existingOpt.get();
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
                    .orElseThrow(() -> new ResponseStatusException(
                            HttpStatus.NOT_FOUND, "Pet with ID " + request.getPetId() + " not found"));
            existing.setPet(pet);
        }
        if (request.getVetId() != null) {
            Veterinarian vet = veterinarianRepository.findById(request.getVetId())
                    .orElseThrow(() -> new ResponseStatusException(
                            HttpStatus.NOT_FOUND, "Veterinarian with ID " + request.getVetId() + " not found"));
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

        return Optional.of(toDTO(appointmentRepository.save(existing)));
    }

    @Transactional
    public boolean delete(Long id) {
        if (!appointmentRepository.existsById(id)) {
            return false;
        }
        appointmentRepository.deleteById(id);
        return true;
    }
}
