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
@RequestMapping("/api/locations")
public class OfficeLocationController {

    private final OrganizationService organizationService;

    public OfficeLocationController(OrganizationService organizationService) {
        this.organizationService = organizationService;
    }

    @GetMapping
    @PreAuthorize("hasAuthority('LOCATION_VIEW')")
    public ResponseEntity<List<OfficeLocationResponse>> list() {
        return ResponseEntity.ok(organizationService.getAllLocations());
    }

    @PostMapping
    @PreAuthorize("hasAuthority('LOCATION_CREATE')")
    public ResponseEntity<OfficeLocationResponse> create(@Valid @RequestBody OfficeLocationRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(organizationService.createLocation(request));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('LOCATION_UPDATE')")
    public ResponseEntity<OfficeLocationResponse> update(@PathVariable Long id, @Valid @RequestBody OfficeLocationRequest request) {
        return ResponseEntity.ok(organizationService.updateLocation(id, request));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('LOCATION_DELETE')")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        organizationService.deleteLocation(id);
        return ResponseEntity.noContent().build();
    }
}
