package com.example.busstationmanagementsystem.controller;

import com.example.busstationmanagementsystem.model.DutyAssignment;
import com.example.busstationmanagementsystem.model.DutyRole;
import com.example.busstationmanagementsystem.model.TripManager;
import com.example.busstationmanagementsystem.service.DutyAssignmentService;
import com.example.busstationmanagementsystem.service.BusTripService;
import com.example.busstationmanagementsystem.service.StaffService;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.validation.BindingResult;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.NoSuchElementException;

@Controller
@RequestMapping("/duty-assignments")
public class DutyAssignmentController {

    private final DutyAssignmentService dutyAssignmentService;
    private final StaffService staffService;
    private final BusTripService busTripService;

    public DutyAssignmentController(DutyAssignmentService dutyAssignmentService, StaffService staffService,
                                    BusTripService busTripService) {
        this.dutyAssignmentService = dutyAssignmentService;
        this.staffService = staffService;
        this.busTripService = busTripService;
    }

    @GetMapping
    public String getAllAssignments(@RequestParam Map<String, String> parameters, Model model) {
        ListQuery query = ListQuery.from(parameters);
        var assignments = dutyAssignmentService.getAllAssignments(query.sort(), query.direction(), query.filters());
        Map<String, String> roleLabels = new LinkedHashMap<>();
        assignments.forEach(assignment -> {
            String roleLabel = staffService.getStaffById(assignment.getStaffId()) instanceof TripManager
                    ? "Trip Manager"
                    : assignment.getRole().name();
            roleLabels.put(assignment.getId(), roleLabel);
        });
        model.addAttribute("assignments", assignments);
        model.addAttribute("roleLabels", roleLabels);
        model.addAttribute("sortField", query.sort());
        model.addAttribute("sortDirection", query.direction());
        model.addAttribute("filters", query.filters());
        model.addAttribute("trips", busTripService.getAllTrips());
        model.addAttribute("staffMembers", staffService.getAllStaff());
        model.addAttribute("roles", DutyRole.values());
        return "duty-assignment/index";
    }

    @GetMapping("/new")
    public String showCreateForm(Model model) {
        model.addAttribute("assignment", new DutyAssignment());
        model.addAttribute("roles", DutyRole.values());
        model.addAttribute("isUpdate", false);
        return "duty-assignment/form";
    }

    @GetMapping("/{id}/edit")
    public String showUpdateForm(@PathVariable("id") String id, Model model) {
        DutyAssignment assignment = dutyAssignmentService.getAssignmentById(id);
        model.addAttribute("assignment", assignment);
        model.addAttribute("roles", DutyRole.values());
        model.addAttribute("isUpdate", true);
        return "duty-assignment/form";
    }

    @PostMapping
    public String createAssignment(
            @Valid @ModelAttribute("assignment") DutyAssignment assignment,
            BindingResult bindingResult,
            Model model) {
        if (bindingResult.hasErrors()) {
            model.addAttribute("roles", DutyRole.values());
            model.addAttribute("isUpdate", false);
            return "duty-assignment/form";
        }
        try {
            dutyAssignmentService.assignDuty(assignment);
        } catch (IllegalArgumentException | IllegalStateException | NoSuchElementException exception) {
            rejectFieldError(bindingResult, exception);
            model.addAttribute("roles", DutyRole.values());
            model.addAttribute("isUpdate", false);
            return "duty-assignment/form";
        }
        return "redirect:/duty-assignments";
    }

    @PostMapping("/{id}")
    public String updateAssignment(@PathVariable("id") String id,
                                   @Valid @ModelAttribute("assignment") DutyAssignment assignment,
                                   BindingResult bindingResult,
                                   Model model) {
        if (bindingResult.hasErrors()) {
            model.addAttribute("roles", DutyRole.values());
            model.addAttribute("isUpdate", true);
            return "duty-assignment/form";
        }
        try {
            dutyAssignmentService.updateAssignment(id, assignment);
        } catch (IllegalArgumentException | IllegalStateException | NoSuchElementException exception) {
            rejectFieldError(bindingResult, exception);
            model.addAttribute("roles", DutyRole.values());
            model.addAttribute("isUpdate", true);
            return "duty-assignment/form";
        }
        return "redirect:/duty-assignments";
    }

    private void rejectFieldError(BindingResult bindingResult, RuntimeException exception) {
        String message = exception.getMessage();
        String normalizedMessage = message.toLowerCase(Locale.ROOT);
        String field;
        if (exception instanceof NoSuchElementException) {
            if (normalizedMessage.startsWith("trip not found")) {
                field = "tripId";
            } else if (normalizedMessage.startsWith("staff member not found")) {
                field = "staffId";
            } else {
                field = "id";
            }
        } else if (normalizedMessage.contains("already assigned")) {
            field = "staffId";
        } else if (normalizedMessage.contains("role")) {
            field = "role";
        } else if (normalizedMessage.contains("trip")) {
            field = "tripId";
        } else if (normalizedMessage.contains("staff")) {
            field = "staffId";
        } else {
            field = "id";
        }
        bindingResult.rejectValue(field, "assignment.invalid", message);
    }

    @GetMapping("/{id}")
    public String showAssignmentDetails(@PathVariable("id") String id, Model model) {
        DutyAssignment assignment = dutyAssignmentService.getAssignmentById(id);
        Map<String, Object> fields = new LinkedHashMap<>();
        fields.put("ID", assignment.getId());
        fields.put("Trip ID", assignment.getTripId());
        fields.put("Staff ID", assignment.getStaffId());
        fields.put("Role", assignment.getRole());
        model.addAttribute("title", "Duty Assignment " + assignment.getId());
        model.addAttribute("fields", fields);
        model.addAttribute("backUrl", "/duty-assignments");
        return "details";
    }

    @PostMapping("/{id}/delete")
    public String deleteAssignment(@PathVariable("id") String id) {
        dutyAssignmentService.deleteAssignment(id);
        return "redirect:/duty-assignments";
    }
}