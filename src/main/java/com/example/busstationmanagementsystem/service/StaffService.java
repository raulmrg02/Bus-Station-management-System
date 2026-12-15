package com.example.busstationmanagementsystem.service;

import com.example.busstationmanagementsystem.model.Driver;
import com.example.busstationmanagementsystem.model.Staff;
import com.example.busstationmanagementsystem.model.TripManager;
import com.example.busstationmanagementsystem.repository.CrudRepository;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.NoSuchElementException;
import java.util.Comparator;
import java.util.Map;

@Service
public class StaffService {
    private final CrudRepository<Staff, String> staffRepository;
    private final DutyAssignmentService dutyAssignmentService;

    public StaffService(CrudRepository<Staff, String> staffRepository, DutyAssignmentService dutyAssignmentService) {
        this.staffRepository = staffRepository;
        this.dutyAssignmentService = dutyAssignmentService;
    }

    public Staff registerStaff(Staff staff) {
        if (staff.getId() == null || staff.getId().isBlank()) {
            throw new IllegalArgumentException("Staff ID cannot be empty");
        }
        if (staffRepository.findById(staff.getId()).isPresent()) {
            throw new IllegalArgumentException("Staff member already exists with ID: " + staff.getId());
        }
        return staffRepository.save(staff);
    }

    public Staff updateStaff(String id, Staff updatedStaff) {
        Staff existingStaff = staffRepository.findById(id)
                .orElseThrow(() -> new NoSuchElementException("Staff member not found: " + id));
        updatedStaff.setId(id);
        updatedStaff.setAssignments(existingStaff.getAssignments());
        return staffRepository.save(updatedStaff);
    }

    public Staff getStaffById(String id) {
        return staffRepository.findById(id)
                .orElseThrow(() -> new NoSuchElementException("Staff member not found: " + id));
    }

    public void deleteById(String id) {
        dutyAssignmentService.getAllAssignments().stream()
                .filter(assignment -> id.equals(assignment.getStaffId()))
                .map(assignment -> assignment.getId())
                .toList()
                .forEach(dutyAssignmentService::deleteAssignment);
        staffRepository.deleteById(id);
    }

    public List<Staff> getAllStaff() {
        return staffRepository.findAll();
    }

    public List<Staff> getAllStaff(String sortBy, String direction) {
        return getAllStaff(sortBy, direction, Map.of());
    }

    public List<Staff> getAllStaff(String sortBy, String direction, Map<String, String> filters) {
        Comparator<Staff> comparator = switch (sortBy == null ? "" : sortBy) {
            case "name" -> Sorting.comparingText(Staff::getName);
            case "type" -> Sorting.comparingText(staff -> staff.getClass().getSimpleName());
            case "details" -> Sorting.comparingText(staff -> staff instanceof Driver driver
                    ? "Experience: " + driver.getYearsOfExperience() + " years"
                    : "Employee Code: " + ((TripManager) staff).getEmployeeCode());
            default -> Sorting.comparingText(Staff::getId);
        };
        List<Staff> staffMembers = Filtering.filter(staffRepository.findAll(), filters, Map.of(
                "id", Staff::getId,
                "name", Staff::getName,
                "type", staff -> staff.getClass().getSimpleName(),
                "details", staff -> staff instanceof Driver driver
                        ? "Experience: " + driver.getYearsOfExperience() + " years"
                        : "Employee Code: " + ((TripManager) staff).getEmployeeCode()));
        return Sorting.sort(staffMembers, comparator, direction);
    }

    public List<Driver> getAllDrivers() {
        return staffRepository.findAll().stream()
                .filter(Driver.class::isInstance)
                .map(Driver.class::cast)
                .toList();
    }

    public List<TripManager> getAllTripManagers() {
        return staffRepository.findAll().stream()
                .filter(TripManager.class::isInstance)
                .map(TripManager.class::cast)
                .toList();
    }

}