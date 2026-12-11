package com.example.tasktracker.controller;

import com.example.tasktracker.dto.VetResponseDTO;
import com.example.tasktracker.repository.VeterinarianRepository;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/vets")
public class VetController {

    private final VeterinarianRepository veterinarianRepository;

    public VetController(VeterinarianRepository veterinarianRepository) {
        this.veterinarianRepository = veterinarianRepository;
    }

    @GetMapping
    public ResponseEntity<List<VetResponseDTO>> listVets() {
        List<VetResponseDTO> vets = veterinarianRepository.findAll().stream()
                .map(v -> new VetResponseDTO(
                        v.getId(),
                        v.getLicenseNumber(),
                        v.getFullName(),
                        v.getSpecialization(),
                        v.getAvailableSlots()
                ))
                .toList();
        return ResponseEntity.ok(vets);
    }
}
