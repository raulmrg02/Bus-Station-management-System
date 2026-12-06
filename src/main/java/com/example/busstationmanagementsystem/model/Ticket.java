package com.example.busstationmanagementsystem.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@Entity
@Table(name = "ticket")
public class Ticket {
    @Id
    @Column(length = 40)
    @NotBlank(message = "Ticket ID is required")
    @Size(max = 40, message = "Ticket ID can have at most 40 characters")
    private String id = IdGenerator.generate("T");
    @Column(name = "trip_id", length = 40)
    @NotBlank(message = "Trip is required")
    private String tripId;
    @Column(name = "passenger_id", length = 40)
    @NotBlank(message = "Passenger is required")
    private String passengerId;
    @NotBlank(message = "Seat number is required")
    @Size(max = 10, message = "Seat number can have at most 10 characters")
    private String seatNumber;
    @DecimalMin(value = "0.0", inclusive = false, message = "Price must be greater than 0")
    @DecimalMax(value = "10000.0", message = "Price cannot be greater than 10000")
    private double price;

    public Ticket() {
    }

    public Ticket(String id, String tripId, String passengerId, String seatNumber, double price) {
        this.id = id;
        this.tripId = tripId;
        this.passengerId = passengerId;
        this.seatNumber = seatNumber;
        this.price = price;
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

    public String getPassengerId() {
        return passengerId;
    }

    public void setPassengerId(String passengerId) {
        this.passengerId = passengerId;
    }

    public String getSeatNumber() {
        return seatNumber;
    }

    public void setSeatNumber(String seatNumber) {
        this.seatNumber = seatNumber;
    }

    public double getPrice() {
        return price;
    }

    public void setPrice(double price) {
        this.price = price;
    }
}