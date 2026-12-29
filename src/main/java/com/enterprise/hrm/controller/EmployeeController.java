package com.enterprise.hrm.controller;

import com.enterprise.hrm.dto.EmployeeDtos.*;
import com.enterprise.hrm.entity.enums.EmploymentStatus;
import com.enterprise.hrm.service.EmployeeService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/employees")
public class EmployeeController {

    private final EmployeeService employeeService;

    public EmployeeController(EmployeeService employeeService) {
        this.employeeService = employeeService;
    }

    @GetMapping
    @PreAuthorize("hasAuthority('EMPLOYEE_VIEW')")
    public ResponseEntity<Page<EmployeeResponse>> search(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) Long departmentId,
            @RequestParam(required = false) Long designationId,
            @RequestParam(required = false) Long locationId,
            @RequestParam(required = false) EmploymentStatus status,
            @PageableDefault(size = 15, sort = "fullName") Pageable pageable) {
        return ResponseEntity.ok(employeeService.searchEmployees(search, departmentId, designationId, locationId, status, pageable));
    }

    @PostMapping
    @PreAuthorize("hasAuthority('EMPLOYEE_CREATE')")
    public ResponseEntity<EmployeeResponse> create(@Valid @RequestBody CreateEmployeeRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(employeeService.createEmployee(request));
    }

    @GetMapping("/me")
    @PreAuthorize("hasAuthority('PROFILE_VIEW_SELF')")
    public ResponseEntity<EmployeeResponse> myProfile() {
        return ResponseEntity.ok(employeeService.getMyProfile());
    }

    @PutMapping("/me/phone")
    @PreAuthorize("hasAuthority('PROFILE_UPDATE_SELF')")
    public ResponseEntity<EmployeeResponse> updateMyPhone(@Valid @RequestBody UpdatePhoneRequest request) {
        return ResponseEntity.ok(employeeService.updateMyPhone(request));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('EMPLOYEE_VIEW') or hasAuthority('PROFILE_VIEW_SELF')")
    public ResponseEntity<EmployeeResponse> getById(@PathVariable Long id) {
        return ResponseEntity.ok(employeeService.getEmployeeById(id));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('EMPLOYEE_UPDATE')")
    public ResponseEntity<EmployeeResponse> update(@PathVariable Long id, @Valid @RequestBody UpdateEmployeeRequest request) {
        return ResponseEntity.ok(employeeService.updateEmployee(id, request));
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasAuthority('EMPLOYEE_STATUS_MANAGE')")
    public ResponseEntity<EmployeeResponse> updateStatus(@PathVariable Long id, @Valid @RequestBody UpdateEmployeeStatusRequest request) {
        return ResponseEntity.ok(employeeService.updateEmployeeStatus(id, request));
    }
}
