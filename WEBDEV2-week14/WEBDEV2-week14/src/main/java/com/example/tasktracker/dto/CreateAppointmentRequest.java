package com.example.tasktracker.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;

public class CreateAppointmentRequest {

    @NotNull(message = "petId is required")
    @Min(value = 1, message = "petId must be at least 1")
    private Long petId;

    @NotNull(message = "vetId is required")
    @Min(value = 1, message = "vetId must be at least 1")
    private Long vetId;

    @NotNull(message = "appointmentDate is required")
    private LocalDate appointmentDate;

    @NotBlank(message = "reason is required")
    @Size(min = 3, max = 255, message = "reason must be between 3 and 255 characters")
    private String reason;

    @Size(max = 30, message = "status must not exceed 30 characters")
    private String status;

    public CreateAppointmentRequest() {
    }

    public Long getPetId() {
        return petId;
    }

    public void setPetId(Long petId) {
        this.petId = petId;
    }

    public Long getVetId() {
        return vetId;
    }

    public void setVetId(Long vetId) {
        this.vetId = vetId;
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
