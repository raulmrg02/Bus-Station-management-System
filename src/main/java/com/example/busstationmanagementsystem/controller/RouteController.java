package com.example.busstationmanagementsystem.controller;

import com.example.busstationmanagementsystem.dto.RouteForm;
import com.example.busstationmanagementsystem.model.Route;
import com.example.busstationmanagementsystem.service.BusStationService;
import com.example.busstationmanagementsystem.service.RouteService;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.validation.BindingResult;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.NoSuchElementException;

@Controller
@RequestMapping("/routes")
public class RouteController {

    private final RouteService routeService;
    private final BusStationService stationService;

    public RouteController(RouteService routeService, BusStationService stationService) {
        this.routeService = routeService;
        this.stationService = stationService;
    }

    @GetMapping
    public String getAllRoutes(@RequestParam Map<String, String> parameters, Model model) {
        ListQuery query = ListQuery.from(parameters);
        model.addAttribute("routes", routeService.getAllRoutes(query.sort(), query.direction(), query.filters()));
        model.addAttribute("sortField", query.sort());
        model.addAttribute("sortDirection", query.direction());
        model.addAttribute("filters", query.filters());
        model.addAttribute("stations", stationService.getAllStations());
        return "route/index";
    }

    @GetMapping("/new")
    public String showCreateForm(Model model) {
        model.addAttribute("routeForm", new RouteForm());
        model.addAttribute("stations", stationService.getAllStations());
        model.addAttribute("isUpdate", false);
        return "route/form";
    }

    @GetMapping("/{id}/edit")
    public String showUpdateForm(@PathVariable String id, Model model) {
        Route route = routeService.getRouteById(id);
        model.addAttribute("routeForm", new RouteForm(route));
        model.addAttribute("stations", stationService.getAllStations());
        model.addAttribute("isUpdate", true);
        return "route/form";
    }

    @PostMapping
    public String createRoute(@Valid @ModelAttribute("routeForm") RouteForm routeForm,
                              BindingResult bindingResult,
                              Model model) {
        if (bindingResult.hasErrors()) {
            model.addAttribute("stations", stationService.getAllStations());
            model.addAttribute("isUpdate", false);
            return "route/form";
        }
        try {
            routeService.createRoute(toRoute(routeForm));
        } catch (IllegalArgumentException | IllegalStateException | NoSuchElementException exception) {
            model.addAttribute("errorMessage", exception.getMessage());
            model.addAttribute("stations", stationService.getAllStations());
            model.addAttribute("isUpdate", false);
            return "route/form";
        }
        return "redirect:/routes";
    }

    @PostMapping("/{id}")
    public String updateRoute(@PathVariable String id,
                              @Valid @ModelAttribute("routeForm") RouteForm routeForm,
                              BindingResult bindingResult,
                              Model model) {
        if (bindingResult.hasErrors()) {
            model.addAttribute("stations", stationService.getAllStations());
            model.addAttribute("isUpdate", true);
            return "route/form";
        }
        try {
            routeService.updateRoute(id, toRoute(routeForm));
        } catch (IllegalArgumentException | IllegalStateException | NoSuchElementException exception) {
            model.addAttribute("errorMessage", exception.getMessage());
            model.addAttribute("stations", stationService.getAllStations());
            model.addAttribute("isUpdate", true);
            return "route/form";
        }
        return "redirect:/routes";
    }

    private Route toRoute(RouteForm routeForm) {
        return new Route(
                routeForm.getId(),
                stationService.getStationById(routeForm.getOriginId()),
                stationService.getStationById(routeForm.getDestinationId()),
                routeForm.getDistance()
        );
    }

    @GetMapping("/{id}")
    public String showRouteDetails(@PathVariable String id, Model model) {
        Route route = routeService.getRouteById(id);
        Map<String, Object> fields = new LinkedHashMap<>();
        fields.put("ID", route.getId());
        fields.put("Origin", route.getOrigin() != null ? route.getOrigin().getName() + " (" + route.getOrigin().getId() + ")" : null);
        fields.put("Destination", route.getDestination() != null ? route.getDestination().getName() + " (" + route.getDestination().getId() + ")" : null);
        fields.put("Distance", route.getDistance());
        fields.put("Trip IDs", route.getTrips().stream().map(trip -> trip.getId()).toList());
        model.addAttribute("title", "Route " + route.getId());
        model.addAttribute("fields", fields);
        model.addAttribute("backUrl", "/routes");
        return "details";
    }

    @PostMapping("/{id}/delete")
    public String deleteRoute(@PathVariable String id) {
        routeService.deleteRoute(id);
        return "redirect:/routes";
    }
}