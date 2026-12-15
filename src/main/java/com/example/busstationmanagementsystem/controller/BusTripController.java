package com.example.busstationmanagementsystem.controller;

import com.example.busstationmanagementsystem.model.BusTrip;
import com.example.busstationmanagementsystem.model.TripStatus;
import com.example.busstationmanagementsystem.service.BusService;
import com.example.busstationmanagementsystem.service.BusTripService;
import com.example.busstationmanagementsystem.service.RouteService;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.validation.BindingResult;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import jakarta.validation.Validator;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.NoSuchElementException;

@Controller
@RequestMapping("/trips")
public class BusTripController {

    private final BusTripService tripService;
    private final Validator validator;
    private final BusService busService;
    private final RouteService routeService;

    public BusTripController(BusTripService tripService, Validator validator,
                             BusService busService, RouteService routeService) {
        this.tripService = tripService;
        this.validator = validator;
        this.busService = busService;
        this.routeService = routeService;
    }

    @GetMapping
    public String getAllTrips(@RequestParam Map<String, String> parameters, Model model) {
        ListQuery query = ListQuery.from(parameters);
        model.addAttribute("trips", tripService.getAllTrips(query.sort(), query.direction(), query.filters()));
        model.addAttribute("sortField", query.sort());
        model.addAttribute("sortDirection", query.direction());
        model.addAttribute("filters", query.filters());
        model.addAttribute("statuses", TripStatus.values());
        model.addAttribute("buses", busService.getAllBuses());
        model.addAttribute("routes", routeService.getAllRoutes());
        return "bus-trip/index";
    }

    @GetMapping("/new")
    public String showCreateForm(Model model) {
        model.addAttribute("trip", new BusTrip());
        model.addAttribute("statuses", TripStatus.values());
        model.addAttribute("isUpdate", false);
        return "bus-trip/form";
    }

    @GetMapping("/{id}/edit")
    public String showUpdateForm(@PathVariable("id") String id, Model model) {
        BusTrip trip = tripService.getTripById(id);
        model.addAttribute("trip", trip);
        model.addAttribute("statuses", TripStatus.values());
        model.addAttribute("isUpdate", true);
        return "bus-trip/form";
    }

    @PostMapping
    public String createTrip(
            @Valid @ModelAttribute("trip") BusTrip trip,
            BindingResult bindingResult,
            Model model) {
        if (bindingResult.hasErrors()) {
            model.addAttribute("statuses", TripStatus.values());
            model.addAttribute("isUpdate", false);
            return "bus-trip/form";
        }
        try {
            tripService.scheduleTrip(trip);
        } catch (IllegalArgumentException | IllegalStateException | NoSuchElementException exception) {
            rejectFieldError(bindingResult, exception);
            model.addAttribute("statuses", TripStatus.values());
            model.addAttribute("isUpdate", false);
            return "bus-trip/form";
        }
        return "redirect:/trips";
    }

    @PostMapping("/{id}")
    public String updateTrip(@PathVariable("id") String id,
                             @ModelAttribute("trip") BusTrip trip,
                             BindingResult bindingResult,
                             Model model) {
        try {
            BusTrip existingTrip = tripService.getTripById(id);
            if (trip.getStartTime() == null) {
                trip.setStartTime(existingTrip.getStartTime());
            }
            if (trip.getArrivalTime() == null) {
                trip.setArrivalTime(existingTrip.getArrivalTime());
            }
            if (!bindingResult.hasErrors()) {
                validator.validate(trip).forEach(violation ->
                        bindingResult.rejectValue(violation.getPropertyPath().toString(),
                                violation.getMessageTemplate(), violation.getMessage()));
            }
            if (bindingResult.hasErrors()) {
                model.addAttribute("statuses", TripStatus.values());
                model.addAttribute("isUpdate", true);
                return "bus-trip/form";
            }
            tripService.updateTrip(id, trip);
        } catch (IllegalArgumentException | IllegalStateException | NoSuchElementException exception) {
            rejectFieldError(bindingResult, exception);
            model.addAttribute("statuses", TripStatus.values());
            model.addAttribute("isUpdate", true);
            return "bus-trip/form";
        }
        return "redirect:/trips";
    }

    private void rejectFieldError(BindingResult bindingResult, RuntimeException exception) {
        String message = exception.getMessage();
        String field;
        if (exception instanceof NoSuchElementException) {
            if (message.startsWith("Assigned route")) {
                field = "routeId";
            } else if (message.startsWith("Assigned bus")) {
                field = "busId";
            } else {
                field = "id";
            }
        } else if (exception instanceof IllegalStateException) {
            field = "busId";
        } else if (message.toLowerCase().contains("arrival time")) {
            field = "arrivalTime";
        } else if (message.toLowerCase().contains("start time")) {
            field = "startTime";
        } else if (message.toLowerCase().contains("route")) {
            field = "routeId";
        } else if (message.toLowerCase().contains("bus")) {
            field = "busId";
        } else {
            field = "id";
        }
        bindingResult.rejectValue(field, "trip.invalid", message);
    }

    @GetMapping("/{id}")
    public String showTripDetails(@PathVariable("id") String id, Model model) {
        BusTrip trip = tripService.getTripById(id);
        Map<String, Object> fields = new LinkedHashMap<>();
        fields.put("ID", trip.getId());
        fields.put("Route ID", trip.getRouteId());
        fields.put("Bus ID", trip.getBusId());
        fields.put("Start Time", trip.getStartTime());
        fields.put("Arrival Time", trip.getArrivalTime());
        fields.put("Status", trip.getStatus());
        fields.put("Ticket IDs", trip.getTickets().stream().map(ticket -> ticket.getId()).toList());
        fields.put("Duty Assignment IDs", trip.getAssignments().stream().map(assignment -> assignment.getId()).toList());
        model.addAttribute("title", "Bus Trip " + trip.getId());
        model.addAttribute("fields", fields);
        model.addAttribute("backUrl", "/trips");
        return "details";
    }

    @PostMapping("/{id}/delete")
    public String deleteTrip(@PathVariable("id") String id) {
        tripService.deleteTrip(id);
        return "redirect:/trips";
    }
}