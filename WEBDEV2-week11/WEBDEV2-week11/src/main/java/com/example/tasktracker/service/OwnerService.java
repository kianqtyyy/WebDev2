package com.example.tasktracker.service;

import com.example.tasktracker.dto.CreateOwnerRequest;
import com.example.tasktracker.dto.OwnerResponseDTO;
import com.example.tasktracker.exception.ResourceNotFoundException;
import com.example.tasktracker.model.Owner;
import com.example.tasktracker.repository.OwnerRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class OwnerService {

    private final OwnerRepository ownerRepository;

    public OwnerService(OwnerRepository ownerRepository) {
        this.ownerRepository = ownerRepository;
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

    @Transactional
    public OwnerResponseDTO create(CreateOwnerRequest request) {
        Owner owner = new Owner(
                request.getFullName().trim(),
                request.getEmail().trim(),
                request.getPhone() != null ? request.getPhone().trim() : null
        );
        return toDTO(ownerRepository.save(owner));
    }
}
