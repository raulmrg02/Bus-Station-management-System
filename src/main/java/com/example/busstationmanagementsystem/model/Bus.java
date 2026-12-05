package com.example.busstationmanagementsystem.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.validation.constraints.*;

@Entity
@Table(name = "bus")
public class Bus {
    @Id
    @Column(length = 20)
    @NotBlank(message = "Bus ID is required")
    @Size(max = 40, message = "Bus ID can have at most 40 characters")
    private String id = IdGenerator.generate("B");
    @NotBlank(message = "Registration number is required")
    @Size(min = 3, max = 20, message = "Registration number must have between 3 and 20 characters")
    private String registrationNumber;
    @Min(value = 1, message = "Capacity must be at least 1")
    @Max(value = 100, message = "Capacity cannot be greater than 100")
    private int capacity;
    @NotNull(message = "Status is required")
    @Enumerated(EnumType.STRING)
    private BusStatus status;
    @NotBlank(message = "Model is required")
    @Size(max = 50, message = "Model can have at most 50 characters")
    private String model; // erweiterung
    @Min(value = 1950, message = "Manufacture year must be 1950 or later")
    @Max(value = 2100, message = "Manufacture year must be 2100 or earlier")
    private int manufactureYear; // erweiterung

    public Bus() {
    }

    public Bus(String id, String registrationNumber, int capacity, BusStatus status, String model, int manufactureYear) {
        this.id = id;
        this.registrationNumber = registrationNumber;
        this.capacity = capacity;
        this.status = status;
        this.model = model;
        this.manufactureYear = manufactureYear;
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getRegistrationNumber() {
        return registrationNumber;
    }

    public void setRegistrationNumber(String registrationNumber) {
        this.registrationNumber = registrationNumber;
    }

    public int getCapacity() {
        return capacity;
    }

    public void setCapacity(int capacity) {
        this.capacity = capacity;
    }

    public BusStatus getStatus() {
        return status;
    }

    public void setStatus(BusStatus status) {
        this.status = status;
    }

    public String getModel() {
        return model;
    }

    public void setModel(String model) {
        this.model = model;
    }

    public int getManufactureYear() {
        return manufactureYear;
    }

    public void setManufactureYear(int manufactureYear) {
        this.manufactureYear = manufactureYear;
    }
}