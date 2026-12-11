package com.example.tasktracker.service;

import com.example.tasktracker.dto.CreateOwnerRequest;
import com.example.tasktracker.dto.OwnerResponseDTO;
import com.example.tasktracker.exception.ResourceNotFoundException;
import com.example.tasktracker.model.Owner;
import com.example.tasktracker.repository.OwnerRepository;
import com.example.tasktracker.repository.PetRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class OwnerService {

    private final OwnerRepository ownerRepository;
    private final PetRepository petRepository;

    public OwnerService(OwnerRepository ownerRepository, PetRepository petRepository) {
        this.ownerRepository = ownerRepository;
        this.petRepository = petRepository;
    }

    public OwnerResponseDTO toDTO(Owner entity) {
        return new OwnerResponseDTO(
                entity.getId(),
                entity.getFullName(),
                entity.getEmail(),
                entity.getPhone()
        );
    }

    @Transactional(readOnly = true)
    public List<OwnerResponseDTO> findAll() {
        return ownerRepository.findAll().stream().map(this::toDTO).toList();
    }

    @Transactional(readOnly = true)
    public OwnerResponseDTO findById(Long id) {
        Owner owner = ownerRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Owner with ID " + id + " not found"));
        return toDTO(owner);
    }

    @PreAuthorize("hasRole('MANAGER')")
    @Transactional
    public OwnerResponseDTO create(CreateOwnerRequest request) {
        String normalizedEmail = request.getEmail().trim();
        if (ownerRepository.existsByEmailIgnoreCase(normalizedEmail)) {
            throw new DataIntegrityViolationException("Owner email '" + normalizedEmail + "' is already registered");
        }
        Owner owner = new Owner(
                request.getFullName().trim(),
                normalizedEmail,
                request.getPhone() != null ? request.getPhone().trim() : null
        );
        return toDTO(ownerRepository.save(owner));
    }

    @PreAuthorize("hasRole('MANAGER')")
    @Transactional
    public OwnerResponseDTO update(Long id, CreateOwnerRequest request) {
        Owner existing = ownerRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Owner with ID " + id + " not found"));
        String normalizedEmail = request.getEmail().trim();
        if (ownerRepository.existsByEmailIgnoreCaseAndIdNot(normalizedEmail, id)) {
            throw new DataIntegrityViolationException("Owner email '" + normalizedEmail + "' is already registered");
        }
        existing.setFullName(request.getFullName().trim());
        existing.setEmail(normalizedEmail);
        existing.setPhone(request.getPhone() != null ? request.getPhone().trim() : null);
        return toDTO(ownerRepository.save(existing));
    }

    @PreAuthorize("hasRole('MANAGER')")
    @Transactional
    public void delete(Long id) {
        if (!ownerRepository.existsById(id)) {
            throw new ResourceNotFoundException("Owner with ID " + id + " not found");
        }
        if (petRepository.existsByOwnerId(id)) {
            throw new DataIntegrityViolationException(
                    "Cannot delete owner ID " + id + " because they still have registered pets");
        }
        ownerRepository.deleteById(id);
    }
}
