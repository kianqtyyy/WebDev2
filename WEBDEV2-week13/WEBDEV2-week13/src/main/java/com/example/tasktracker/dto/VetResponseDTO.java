package com.example.tasktracker.dto;

public class VetResponseDTO {

    private Long id;
    private String licenseNumber;
    private String fullName;
    private String specialization;

    public VetResponseDTO() {
    }

    public VetResponseDTO(Long id, String licenseNumber, String fullName, String specialization) {
        this.id = id;
        this.licenseNumber = licenseNumber;
        this.fullName = fullName;
        this.specialization = specialization;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getLicenseNumber() {
        return licenseNumber;
    }

    public void setLicenseNumber(String licenseNumber) {
        this.licenseNumber = licenseNumber;
    }

    public String getFullName() {
        return fullName;
    }

    public void setFullName(String fullName) {
        this.fullName = fullName;
    }

    public String getSpecialization() {
        return specialization;
    }

    public void setSpecialization(String specialization) {
        this.specialization = specialization;
    }
}
