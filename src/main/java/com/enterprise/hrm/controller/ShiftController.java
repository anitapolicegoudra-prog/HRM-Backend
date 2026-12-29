package com.enterprise.hrm.controller;

import com.enterprise.hrm.dto.OrganizationDtos.*;
import com.enterprise.hrm.service.OrganizationService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/shifts")
public class ShiftController {

    private final OrganizationService organizationService;

    public ShiftController(OrganizationService organizationService) {
        this.organizationService = organizationService;
    }

    @GetMapping
    @PreAuthorize("hasAuthority('SHIFT_VIEW')")
    public ResponseEntity<List<ShiftResponse>> list() {
        return ResponseEntity.ok(organizationService.getAllShifts());
    }

    @PostMapping
    @PreAuthorize("hasAuthority('SHIFT_MANAGE')")
    public ResponseEntity<ShiftResponse> create(@Valid @RequestBody ShiftRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(organizationService.createShift(request));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('SHIFT_MANAGE')")
    public ResponseEntity<ShiftResponse> update(@PathVariable Long id, @Valid @RequestBody ShiftRequest request) {
        return ResponseEntity.ok(organizationService.updateShift(id, request));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('SHIFT_MANAGE')")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        organizationService.deleteShift(id);
        return ResponseEntity.noContent().build();
    }
}
