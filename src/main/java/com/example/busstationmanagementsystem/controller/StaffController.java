package com.example.busstationmanagementsystem.controller;

import com.example.busstationmanagementsystem.dto.StaffForm;
import com.example.busstationmanagementsystem.model.Driver;
import com.example.busstationmanagementsystem.model.Staff;
import com.example.busstationmanagementsystem.model.TripManager;
import com.example.busstationmanagementsystem.service.StaffService;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validator;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;

import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;

@Controller
@RequestMapping("/staff")
public class StaffController {
    private final StaffService staffService;
    private final Validator validator;

    public StaffController(StaffService staffService, Validator validator) {
        this.staffService = staffService;
        this.validator = validator;
    }

    @GetMapping
    public String getAllStaff(@RequestParam Map<String, String> parameters, Model model) {
        ListQuery query = ListQuery.from(parameters);
        model.addAttribute("staffList", staffService.getAllStaff(query.sort(), query.direction(), query.filters()));
        model.addAttribute("sortField", query.sort());
        model.addAttribute("sortDirection", query.direction());
        model.addAttribute("filters", query.filters());
        model.addAttribute("staffTypes", List.of("Driver", "TripManager"));
        return "staff/index";
    }

    @GetMapping("/new")
    public String showCreateForm(Model model) {
        model.addAttribute("staffForm", new StaffForm());
        model.addAttribute("isUpdate", false);
        return "staff/form";
    }

    @GetMapping("/{id}/edit")
    public String showUpdateForm(@PathVariable("id") String id, Model model) {
        model.addAttribute("staffForm", new StaffForm(staffService.getStaffById(id)));
        model.addAttribute("isUpdate", true);
        return "staff/form";
    }

    @PostMapping
    public String createStaff(@ModelAttribute("staffForm") StaffForm staffForm,
                              BindingResult bindingResult,
                              Model model) {
        return saveStaff(null, staffForm, bindingResult, model);
    }

    @PostMapping("/{id}")
    public String updateStaff(@PathVariable("id") String pathId,
                              @ModelAttribute("staffForm") StaffForm staffForm,
                              BindingResult bindingResult,
                              Model model) {
        return saveStaff(pathId, staffForm, bindingResult, model);
    }

    private String saveStaff(String pathId, StaffForm form, BindingResult bindingResult, Model model) {
        boolean isUpdate = pathId != null;
        Staff staff = toStaff(form, bindingResult);
        if (staff != null) {
            validate(staff, bindingResult);
        }
        if (bindingResult.hasErrors()) {
            model.addAttribute("isUpdate", isUpdate);
            return "staff/form";
        }
        try {
            if (isUpdate) {
                staffService.updateStaff(pathId, staff);
            } else {
                staffService.registerStaff(staff);
            }
        } catch (IllegalArgumentException | IllegalStateException | NoSuchElementException exception) {
            model.addAttribute("errorMessage", exception.getMessage());
            model.addAttribute("isUpdate", isUpdate);
            return "staff/form";
        }
        return "redirect:/staff";
    }

    /**
     * Builds the Driver or TripManager the form describes. Only the fields of the selected type are
     * used, so a manager is never rejected because of the (hidden) years of experience, and the other
     * way round. Returns null when the staff type itself is invalid.
     */
    private Staff toStaff(StaffForm form, BindingResult bindingResult) {
        String type = form.getStaffType();
        if (StaffForm.DRIVER.equalsIgnoreCase(type)) {
            Driver driver = new Driver();
            driver.setId(form.getId());
            driver.setName(form.getName());
            if (form.getYearsOfExperience() != null) {
                driver.setYearsOfExperience(form.getYearsOfExperience());
            } else if (!bindingResult.hasFieldErrors("yearsOfExperience")) {
                bindingResult.rejectValue("yearsOfExperience", "required", "Years of experience is required");
            }
            return driver;
        }
        if (StaffForm.MANAGER.equalsIgnoreCase(type)) {
            TripManager manager = new TripManager();
            manager.setId(form.getId());
            manager.setName(form.getName());
            manager.setEmployeeCode(form.getEmployeeCode());
            return manager;
        }
        bindingResult.rejectValue("staffType", "invalid", "Select a valid staff type");
        return null;
    }

    /** Runs the bean validation annotations of the model and shows each violation on its form field. */
    private void validate(Staff staff, BindingResult bindingResult) {
        validator.validate(staff).stream()
                .sorted(Comparator.comparing((ConstraintViolation<Staff> v) -> v.getPropertyPath().toString())
                        .thenComparing(ConstraintViolation::getMessage))
                .forEach(v -> bindingResult.rejectValue(
                        v.getPropertyPath().toString(),
                        v.getConstraintDescriptor().getAnnotation().annotationType().getSimpleName(),
                        v.getMessage()));
    }

    @GetMapping("/{id}")
    public String showStaffDetails(@PathVariable("id") String id, Model model) {
        Staff staff = staffService.getStaffById(id);
        Map<String, Object> fields = new LinkedHashMap<>();
        fields.put("ID", staff.getId());
        fields.put("Name", staff.getName());
        fields.put("Type", staff.getClass().getSimpleName());
        if (staff instanceof Driver) {
            fields.put("Years of Experience", ((Driver) staff).getYearsOfExperience());
        } else if (staff instanceof TripManager) {
            fields.put("Employee Code", ((TripManager) staff).getEmployeeCode());
        }
        fields.put("Duty Assignment IDs", staff.getAssignments().stream().map(assignment -> assignment.getId()).toList());
        model.addAttribute("title", "Staff " + staff.getId());
        model.addAttribute("fields", fields);
        model.addAttribute("backUrl", "/staff");
        return "details";
    }

    @PostMapping("/{id}/delete")
    public String deleteStaff(@PathVariable("id") String id) {
        staffService.deleteById(id);
        return "redirect:/staff";
    }
}