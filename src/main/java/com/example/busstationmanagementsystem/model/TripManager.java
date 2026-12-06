package com.example.busstationmanagementsystem.model;

import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

@Entity
@DiscriminatorValue("TRIP_MANAGER")
public class TripManager extends Staff {
    @NotBlank(message = "Employee code is required")
    @Size(min = 3, max = 20, message = "Employee code must have between 3 and 20 characters")
    @Pattern(regexp = "[A-Za-z0-9-]+", message = "Employee code can only contain letters, digits and hyphens")
    private String employeeCode;

    public TripManager() {
        super();
    }

    public TripManager(String id, String name, String employeeCode) {
        super(id, name);
        this.employeeCode = employeeCode;
    }

    public String getEmployeeCode() {
        return this.employeeCode;
    }

    public void setEmployeeCode(String newEmployeeCode) {
        this.employeeCode = newEmployeeCode;
    }
}
