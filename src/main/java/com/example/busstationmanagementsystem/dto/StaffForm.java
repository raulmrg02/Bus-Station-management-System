package com.example.busstationmanagementsystem.dto;

import com.example.busstationmanagementsystem.model.Driver;
import com.example.busstationmanagementsystem.model.IdGenerator;
import com.example.busstationmanagementsystem.model.Staff;
import com.example.busstationmanagementsystem.model.TripManager;

/**
 * Form backing object for the staff form. Staff is abstract (Driver / TripManager), so the form
 * cannot bind to the model directly. The constraints live on the model classes: the controller
 * builds the matching Driver or TripManager from this form, validates it and reports the
 * violations on the form's fields.
 */
public class StaffForm {
    public static final String DRIVER = "DRIVER";
    public static final String MANAGER = "MANAGER";

    private String id = IdGenerator.generate("SF");
    private String name;
    private String staffType = DRIVER;
    private Integer yearsOfExperience = 0;
    private String employeeCode;

    public StaffForm() {
    }

    public StaffForm(Staff staff) {
        this.id = staff.getId();
        this.name = staff.getName();
        if (staff instanceof Driver driver) {
            this.staffType = DRIVER;
            this.yearsOfExperience = driver.getYearsOfExperience();
        } else if (staff instanceof TripManager manager) {
            this.staffType = MANAGER;
            this.employeeCode = manager.getEmployeeCode();
        }
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getStaffType() {
        return staffType;
    }

    public void setStaffType(String staffType) {
        this.staffType = staffType;
    }

    public Integer getYearsOfExperience() {
        return yearsOfExperience;
    }

    public void setYearsOfExperience(Integer yearsOfExperience) {
        this.yearsOfExperience = yearsOfExperience;
    }

    public String getEmployeeCode() {
        return employeeCode;
    }

    public void setEmployeeCode(String employeeCode) {
        this.employeeCode = employeeCode;
    }
}