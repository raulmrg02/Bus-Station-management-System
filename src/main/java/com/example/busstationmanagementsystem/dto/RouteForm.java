package com.example.busstationmanagementsystem.dto;

import com.example.busstationmanagementsystem.model.IdGenerator;
import com.example.busstationmanagementsystem.model.Route;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public class RouteForm {
    @NotBlank(message = "Route ID is required")
    @Size(max = 40, message = "Route ID can have at most 40 characters")
    private String id = IdGenerator.generate("RT");

    @NotBlank(message = "Origin station is required")
    private String originId;

    @NotBlank(message = "Destination station is required")
    private String destinationId;

    @NotNull(message = "Distance is required")
    @DecimalMin(value = "0.0", inclusive = false, message = "Distance must be greater than 0")
    private BigDecimal distance;

    public RouteForm() {
    }

    public RouteForm(Route route) {
        this.id = route.getId();
        this.originId = route.getOrigin() == null ? null : route.getOrigin().getId();
        this.destinationId = route.getDestination() == null ? null : route.getDestination().getId();
        this.distance = route.getDistance();
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getOriginId() {
        return originId;
    }

    public void setOriginId(String originId) {
        this.originId = originId;
    }

    public String getDestinationId() {
        return destinationId;
    }

    public void setDestinationId(String destinationId) {
        this.destinationId = destinationId;
    }

    public BigDecimal getDistance() {
        return distance;
    }

    public void setDistance(BigDecimal distance) {
        this.distance = distance;
    }
}
