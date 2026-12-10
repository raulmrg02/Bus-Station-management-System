package com.example.busstationmanagementsystem.model;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.ForeignKey;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

@Entity
@Table(name = "bus_route")
public class Route {
    @Id
    @Column(length = 40)
    @NotBlank(message = "Route ID is required")
    @Size(max = 40, message = "Route ID can have at most 40 characters")
    private String id = IdGenerator.generate("RT");
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "origin_station_id",
            foreignKey = @ForeignKey(name = "fk_bus_route_origin_station",
                    foreignKeyDefinition = "FOREIGN KEY (origin_station_id) REFERENCES bus_station(id) ON DELETE RESTRICT"))
    @NotNull(message = "Origin station is required")
    private BusStation origin;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "destination_station_id",
            foreignKey = @ForeignKey(name = "fk_bus_route_destination_station",
                    foreignKeyDefinition = "FOREIGN KEY (destination_station_id) REFERENCES bus_station(id) ON DELETE RESTRICT"))
    @NotNull(message = "Destination station is required")
    private BusStation destination;
    @NotNull(message = "Distance is required")
    @DecimalMin(value = "0.0", inclusive = false, message = "Distance must be greater than 0")
    private BigDecimal distance;
    @OneToMany
    @JoinColumn(name = "route_id", referencedColumnName = "id", insertable = false, updatable = false)
    private List<BusTrip> trips = new ArrayList<>();

    public Route() {
    }

    public Route(String id, BusStation origin, BusStation destination, BigDecimal distance) {
        this.id = id;
        this.origin = origin;
        this.destination = destination;
        this.distance = distance;
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public BusStation getOrigin() {
        return origin;
    }

    public void setOrigin(BusStation origin) {
        this.origin = origin;
    }

    public BusStation getDestination() {
        return destination;
    }

    public void setDestination(BusStation destination) {
        this.destination = destination;
    }

    public BigDecimal getDistance() {
        return distance;
    }

    public void setDistance(BigDecimal distance) {
        this.distance = distance;
    }

    public List<BusTrip> getTrips() {
        return trips;
    }

    public void setTrips(List<BusTrip> trips) {
        this.trips = trips;
    }
}
