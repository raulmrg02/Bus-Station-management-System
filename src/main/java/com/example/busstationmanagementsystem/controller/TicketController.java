package com.example.busstationmanagementsystem.controller;

import com.example.busstationmanagementsystem.model.Ticket;
import com.example.busstationmanagementsystem.service.BusTripService;
import com.example.busstationmanagementsystem.service.TicketService;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.NoSuchElementException;

@Controller
@RequestMapping("/tickets")
public class TicketController {

    private final TicketService ticketService;
    private final BusTripService busTripService;

    public TicketController(TicketService ticketService,
                            BusTripService busTripService) {
        this.ticketService = ticketService;
        this.busTripService = busTripService;
    }

    @GetMapping
    public String getAllTickets(@RequestParam Map<String, String> parameters, Model model) {
        ListQuery query = ListQuery.from(parameters);
        model.addAttribute("tickets", ticketService.getAllTickets(query.sort(), query.direction(), query.filters()));
        model.addAttribute("sortField", query.sort());
        model.addAttribute("sortDirection", query.direction());
        model.addAttribute("filters", query.filters());
        model.addAttribute("trips", busTripService.getAllTrips());
        model.addAttribute("passengers", ticketService.getAllPassengers());
        return "ticket/index";
    }

    @GetMapping("/new")
    public String showCreateForm(Model model) {
        model.addAttribute("ticket", new Ticket());
        addFormData(model, false);
        return "ticket/form";
    }

    @GetMapping("/{id}/edit")
    public String showUpdateForm(@PathVariable String id, Model model) {
        model.addAttribute("ticket", findTicket(id));
        addFormData(model, true);
        return "ticket/form";
    }

    @PostMapping
    public String bookTicket(@Valid @ModelAttribute("ticket") Ticket ticket,
                             BindingResult bindingResult,
                             Model model) {
        if (bindingResult.hasErrors()) {
            addFormData(model, false);
            return "ticket/form";
        }
        try {
            ticketService.bookTicket(ticket);
        } catch (IllegalArgumentException | IllegalStateException | NoSuchElementException exception) {
            model.addAttribute("errorMessage", exception.getMessage());
            addFormData(model, false);
            return "ticket/form";
        }
        return "redirect:/tickets";
    }

    @PostMapping("/{id}")
    public String updateTicket(@PathVariable("id") String id,
                               @Valid @ModelAttribute("ticket") Ticket ticket,
                               BindingResult bindingResult,
                               Model model) {
        if (bindingResult.hasErrors()) {
            addFormData(model, true);
            return "ticket/form";
        }
        try {
            ticketService.updateTicket(id, ticket);
        } catch (IllegalArgumentException | IllegalStateException | NoSuchElementException exception) {
            model.addAttribute("errorMessage", exception.getMessage());
            addFormData(model, true);
            return "ticket/form";
        }
        return "redirect:/tickets";
    }

    private void addFormData(Model model, boolean isUpdate) {
        model.addAttribute("trips", busTripService.getAllTrips());
        model.addAttribute("passengers", ticketService.getAllPassengers());
        model.addAttribute("isUpdate", isUpdate);
    }

    private Ticket findTicket(String id) {
        return ticketService.getAllTickets().stream()
                .filter(item -> item.getId().equals(id))
                .findFirst()
                .orElseThrow(() -> new NoSuchElementException("Ticket not found: " + id));
    }

    @GetMapping("/{id}")
    public String showTicketDetails(@PathVariable String id, Model model) {
        Ticket ticket = findTicket(id);
        Map<String, Object> fields = new LinkedHashMap<>();
        fields.put("ID", ticket.getId());
        fields.put("Trip ID", ticket.getTripId());
        fields.put("Passenger ID", ticket.getPassengerId());
        fields.put("Seat Number", ticket.getSeatNumber());
        fields.put("Price", ticket.getPrice());
        model.addAttribute("title", "Ticket " + ticket.getId());
        model.addAttribute("fields", fields);
        model.addAttribute("backUrl", "/tickets");
        return "details";
    }

    @PostMapping("/{id}/delete")
    public String deleteTicket(@PathVariable String id) {
        ticketService.deleteTicket(id);
        return "redirect:/tickets";
    }
}