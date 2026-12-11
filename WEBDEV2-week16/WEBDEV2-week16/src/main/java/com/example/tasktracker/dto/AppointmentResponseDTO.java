package com.example.tasktracker.dto;

import java.time.LocalDate;

public class AppointmentResponseDTO {

    private Long id;
    private Long petId;
    private String petName;
    private Long vetId;
    private String vetName;
    private LocalDate appointmentDate;
    private String reason;
    private String status;

    public AppointmentResponseDTO() {
    }

    public AppointmentResponseDTO(
            Long id,
            Long petId,
            String petName,
            Long vetId,
            String vetName,
            LocalDate appointmentDate,
            String reason,
            String status) {
        this.id = id;
        this.petId = petId;
        this.petName = petName;
        this.vetId = vetId;
        this.vetName = vetName;
        this.appointmentDate = appointmentDate;
        this.reason = reason;
        this.status = status;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getPetId() {
        return petId;
    }

    public void setPetId(Long petId) {
        this.petId = petId;
    }

    public String getPetName() {
        return petName;
    }

    public void setPetName(String petName) {
        this.petName = petName;
    }

    public Long getVetId() {
        return vetId;
    }

    public void setVetId(Long vetId) {
        this.vetId = vetId;
    }

    public String getVetName() {
        return vetName;
    }

    public void setVetName(String vetName) {
        this.vetName = vetName;
    }

    public LocalDate getAppointmentDate() {
        return appointmentDate;
    }

    public void setAppointmentDate(LocalDate appointmentDate) {
        this.appointmentDate = appointmentDate;
    }

    public String getReason() {
        return reason;
    }

    public void setReason(String reason) {
        this.reason = reason;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }
}
