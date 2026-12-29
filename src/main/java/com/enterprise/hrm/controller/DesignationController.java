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
@RequestMapping("/api/designations")
public class DesignationController {

    private final OrganizationService organizationService;

    public DesignationController(OrganizationService organizationService) {
        this.organizationService = organizationService;
    }

    @GetMapping
    @PreAuthorize("hasAuthority('DESIGNATION_VIEW')")
    public ResponseEntity<List<DesignationResponse>> list() {
        return ResponseEntity.ok(organizationService.getAllDesignations());
    }

    @PostMapping
    @PreAuthorize("hasAuthority('DESIGNATION_MANAGE')")
    public ResponseEntity<DesignationResponse> create(@Valid @RequestBody DesignationRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(organizationService.createDesignation(request));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('DESIGNATION_MANAGE')")
    public ResponseEntity<DesignationResponse> update(@PathVariable Long id, @Valid @RequestBody DesignationRequest request) {
        return ResponseEntity.ok(organizationService.updateDesignation(id, request));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('DESIGNATION_MANAGE')")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        organizationService.deleteDesignation(id);
        return ResponseEntity.noContent().build();
    }
}
