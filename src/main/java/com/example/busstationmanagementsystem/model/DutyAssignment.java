package com.example.busstationmanagementsystem.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.ForeignKey;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

@Entity
@Table(name = "duty_assignment",
        uniqueConstraints = @UniqueConstraint(name = "uk_duty_assignment_trip_staff", columnNames = {"trip_id", "staff_id"}))
public class DutyAssignment {
    @Id
    @Column(length = 40)
    @NotBlank(message = "Assignment ID is required")
    @Size(max = 40, message = "Assignment ID can have at most 40 characters")
    private String id = IdGenerator.generate("DA");
    @Column(name = "trip_id", length = 40)
    @NotBlank(message = "Trip ID is required")
    private String tripId;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "trip_id", referencedColumnName = "id", insertable = false, updatable = false,
            foreignKey = @ForeignKey(name = "fk_duty_assignment_trip",
                    foreignKeyDefinition = "FOREIGN KEY (trip_id) REFERENCES bus_trip(id) ON DELETE RESTRICT"))
    private BusTrip trip;
    @Column(name = "staff_id", length = 40)
    @NotBlank(message = "Staff ID is required")
    private String staffId;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "staff_id", referencedColumnName = "id", insertable = false, updatable = false,
            foreignKey = @ForeignKey(name = "fk_duty_assignment_staff",
                    foreignKeyDefinition = "FOREIGN KEY (staff_id) REFERENCES staff(id) ON DELETE RESTRICT"))
    private Staff staff;
    @NotNull(message = "Role is required")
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