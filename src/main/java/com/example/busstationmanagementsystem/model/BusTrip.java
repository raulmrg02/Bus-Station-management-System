package com.example.busstationmanagementsystem.model;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;

@Entity
@Table(name = "bus_trip")
public class BusTrip {
    @Id
    @Column(length = 40)
    private String id = IdGenerator.generate("TR");
    @Column(name = "route_id", length = 40)
    private String routeId;
    @Column(name = "bus_id", length = 40)
    private String busId;
    private LocalDateTime startTime;
    private LocalDateTime arrivalTime; // erweiterung
    @OneToMany
    @JoinColumn(name = "trip_id", referencedColumnName = "id", insertable = false, updatable = false)
    private List<Ticket> tickets = new ArrayList<>();
    @OneToMany
    @JoinColumn(name = "trip_id", referencedColumnName = "id", insertable = false, updatable = false)
    private List<DutyAssignment> assignments = new ArrayList<>();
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
