package com.example.busstationmanagementsystem.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "duty_assignment")
public class DutyAssignment {
    @Id
    @Column(length = 40)
    private String id = IdGenerator.generate("DA");
    @Column(name = "trip_id", length = 40)
    private String tripId;
    @Column(name = "staff_id", length = 40)
    private String staffId;
    @Enumerated(EnumType.STRING)
    private DutyRole role;

    public DutyAssignment() {
    }

    public DutyAssignment(String id, String tripId, String staffId, DutyRole role) {
        this.id = id;
        this.tripId = tripId;
        this.staffId = staffId;
        this.role = role;
    }

    public DutyAssignment(String id, String tripId, String staffId) {
        this.id = id;
        this.tripId = tripId;
        this.staffId = staffId;
        this.role = null;
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getTripId() {
        return tripId;
    }

    public void setTripId(String tripId) {
        this.tripId = tripId;
    }

    public String getStaffId() {
        return staffId;
    }

    public void setStaffId(String staffId) {
        this.staffId = staffId;
    }

    public DutyRole getRole() {
        return role;
    }

    public void setRole(DutyRole role) {
        this.role = role;
    }
}