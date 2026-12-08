package com.example.busstationmanagementsystem.model;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.format.annotation.DateTimeFormat;
import org.hibernate.annotations.Fetch;
import org.hibernate.annotations.FetchMode;

@Entity
@Table(name = "bus_trip")
public class BusTrip {
    @Id
    @Column(length = 40)
    @NotBlank(message = "Trip ID is required")
    @Size(max = 40, message = "Trip ID can have at most 40 characters")
    private String id = IdGenerator.generate("TR");
    @Column(name = "route_id", length = 40)
    @NotBlank(message = "Route ID is required")
    private String routeId;
    @Column(name = "bus_id", length = 40)
    @NotBlank(message = "Bus ID is required")
    private String busId;
    @NotNull(message = "Start time is required")
    @DateTimeFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss")
    private LocalDateTime startTime;
    @NotNull(message = "Arrival time is required")
    @DateTimeFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss")
    private LocalDateTime arrivalTime; // erweiterung
    @OneToMany(fetch = FetchType.EAGER)
    @Fetch(FetchMode.SUBSELECT)
    @JoinColumn(name = "trip_id", referencedColumnName = "id", insertable = false, updatable = false)
    private List<Ticket> tickets = new ArrayList<>();
    @OneToMany(fetch = FetchType.EAGER)
    @Fetch(FetchMode.SUBSELECT)
    @JoinColumn(name = "trip_id", referencedColumnName = "id", insertable = false, updatable = false)
    private List<DutyAssignment> assignments = new ArrayList<>();
    @NotNull(message = "Status is required")
    @Enumerated(EnumType.STRING)
    private TripStatus status;

    public BusTrip() {
    }

    public BusTrip(String id, String routeId, String busId, LocalDateTime startTime, LocalDateTime arrivalTime, TripStatus status) {
        this.id = id;
        this.routeId = routeId;
        this.busId = busId;
        this.startTime = startTime;
        this.arrivalTime = arrivalTime;
        this.status = status;
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getRouteId() {
        return routeId;
    }

    public void setRouteId(String routeId) {
        this.routeId = routeId;
    }

    public String getBusId() {
        return busId;
    }

    public void setBusId(String busId) {
        this.busId = busId;
    }

    public LocalDateTime getStartTime() {
        return startTime;
    }

    public void setStartTime(LocalDateTime startTime) {
        this.startTime = startTime;
    }

    public LocalDateTime getArrivalTime() {
        return arrivalTime;
    }

    public void setArrivalTime(LocalDateTime arrivalTime) {
        this.arrivalTime = arrivalTime;
    }

    public List<Ticket> getTickets() {
        return tickets;
    }

    public void setTickets(List<Ticket> tickets) {
        this.tickets = tickets;
    }

    public List<DutyAssignment> getAssignments() {
        return assignments;
    }

    public void setAssignments(List<DutyAssignment> assignments) {
        this.assignments = assignments;
    }

    public TripStatus getStatus() {
        return status;
    }

    public void setStatus(TripStatus status) {
        this.status = status;
    }
}
