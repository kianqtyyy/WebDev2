package com.example.tasktracker.repository;

import com.example.tasktracker.model.Appointment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface AppointmentRepository extends JpaRepository<Appointment, Long> {

    @Query("SELECT a FROM Appointment a JOIN FETCH a.pet JOIN FETCH a.veterinarian")
    List<Appointment> findAllWithDetails();

    @Query("SELECT a FROM Appointment a JOIN FETCH a.pet JOIN FETCH a.veterinarian WHERE a.id = :id")
    Optional<Appointment> findByIdWithDetails(@Param("id") Long id);

    boolean existsByPetIdAndAppointmentDate(Long petId, LocalDate appointmentDate);

    boolean existsByPetIdAndAppointmentDateAndIdNot(Long petId, LocalDate appointmentDate, Long id);
}
