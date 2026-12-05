package com.example.busstationmanagementsystem.model;

import java.util.ArrayList;
import java.util.List;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Transient;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@Entity
@Table(name = "bus_station")
public class BusStation {
    @Id
    @Column(length = 40)
    @NotBlank(message = "Station ID is required")
    @Size(max = 40, message = "Station ID can have at most 40 characters")
    private String id = IdGenerator.generate("ST");
    @NotBlank(message = "Name is required")
    @Size(min = 2, max = 100, message = "Name must have between 2 and 100 characters")
    private String name;
    @NotBlank(message = "City is required")
    @Size(min = 2, max = 100, message = "City must have between 2 and 100 characters")
    private String city;
    @Transient
    private List<BusTrip> trips = new ArrayList<>();

    public BusStation() {
    }

    public BusStation(String id, String name, String city) {
        this.id = id;
        this.name = name;
        this.city = city;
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

    public String getCity() {
        return city;
    }

    public void setCity(String city) {
        this.city = city;
    }

    public List<BusTrip> getTrips() {
        return trips;
    }

    public void setTrips(List<BusTrip> trips) {
        this.trips = trips;
    }
}