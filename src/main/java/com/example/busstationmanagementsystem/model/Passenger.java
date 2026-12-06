package com.example.busstationmanagementsystem.model;

import java.util.ArrayList;
import java.util.List;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@Entity
@Table(name = "passenger")
public class Passenger {
    @Id
    @Column(length = 40)
    @NotBlank(message = "Passenger ID is required")
    @Size(max = 40, message = "Passenger ID can have at most 40 characters")
    private String id = IdGenerator.generate("P");
    @NotBlank(message = "Name is required")
    @Size(min = 2, max = 100, message = "Name must have between 2 and 100 characters")
    private String name;
    @NotBlank(message = "Currency is required")
    @Size(min = 3, max = 3, message = "Currency must be a 3-character code")
    private String currency;
    @Email(message = "Email must be a valid email address")
    @Size(max = 254, message = "Email can have at most 254 characters")
    private String email; // erweiterung
    @OneToMany
    @JoinColumn(name = "passenger_id", referencedColumnName = "id", insertable = false, updatable = false)
    private List<Ticket> tickets = new ArrayList<>();

    public Passenger() {
    }

    public Passenger(String id, String name, String currency, String email) {
        this.id = id;
        this.name = name;
        this.currency = currency;
        this.email = email;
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

    public String getCurrency() {
        return currency;
    }

    public void setCurrency(String currency) {
        this.currency = currency;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public List<Ticket> getTickets() {
        return tickets;
    }

    public void setTickets(List<Ticket> tickets) {
        this.tickets = tickets;
    }
}
