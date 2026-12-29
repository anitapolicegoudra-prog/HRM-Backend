package com.enterprise.hrm.controller;

import com.enterprise.hrm.dto.LeaveDtos.*;
import com.enterprise.hrm.service.LeaveService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/leaves")
public class LeaveController {

    private final LeaveService leaveService;

    public LeaveController(LeaveService leaveService) {
        this.leaveService = leaveService;
    }

    @GetMapping("/types")
    @PreAuthorize("hasAuthority('LEAVE_SELF') or hasAuthority('LEAVE_ADMIN')")
    public ResponseEntity<List<LeaveTypeResponse>> listTypes() {
        return ResponseEntity.ok(leaveService.getLeaveTypes());
    }

    @PostMapping("/types")
    @PreAuthorize("hasAuthority('LEAVE_ADMIN')")
    public ResponseEntity<LeaveTypeResponse> createType(@Valid @RequestBody LeaveTypeRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(leaveService.createLeaveType(request));
    }

    @GetMapping("/balances/me")
    @PreAuthorize("hasAuthority('LEAVE_SELF')")
    public ResponseEntity<List<LeaveBalanceResponse>> myBalances() {
        return ResponseEntity.ok(leaveService.getMyBalances());
    }

    @PostMapping
    @PreAuthorize("hasAuthority('LEAVE_SELF')")
    public ResponseEntity<LeaveRequestResponse> apply(@Valid @RequestBody LeaveApplyRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(leaveService.applyLeave(request));
    }

    @PostMapping("/{id}/cancel")
    @PreAuthorize("hasAuthority('LEAVE_SELF')")
    public ResponseEntity<LeaveRequestResponse> cancel(@PathVariable Long id) {
        return ResponseEntity.ok(leaveService.cancelLeave(id));
    }

    @GetMapping("/me")
    @PreAuthorize("hasAuthority('LEAVE_SELF')")
    public ResponseEntity<Page<LeaveRequestResponse>> myLeaves(@PageableDefault(size = 20) Pageable pageable) {
        return ResponseEntity.ok(leaveService.getMyLeaves(pageable));
    }

    @GetMapping("/team")
    @PreAuthorize("hasAuthority('LEAVE_TEAM_REVIEW')")
    public ResponseEntity<Page<LeaveRequestResponse>> teamLeaves(@PageableDefault(size = 20) Pageable pageable) {
        return ResponseEntity.ok(leaveService.getTeamLeaves(pageable));
    }

    @GetMapping("/admin")
    @PreAuthorize("hasAuthority('LEAVE_ADMIN')")
    public ResponseEntity<Page<LeaveRequestResponse>> allLeaves(@PageableDefault(size = 20) Pageable pageable) {
        return ResponseEntity.ok(leaveService.getAllLeaves(pageable));
    }

    @PostMapping("/{id}/approve")
    @PreAuthorize("hasAuthority('LEAVE_TEAM_REVIEW') or hasAuthority('LEAVE_ADMIN')")
    public ResponseEntity<LeaveRequestResponse> approve(
            @PathVariable Long id,
            @RequestBody(required = false) LeaveReviewRequest request) {
        return ResponseEntity.ok(leaveService.approveLeave(id, request));
    }

    @PostMapping("/{id}/reject")
    @PreAuthorize("hasAuthority('LEAVE_TEAM_REVIEW') or hasAuthority('LEAVE_ADMIN')")
    public ResponseEntity<LeaveRequestResponse> reject(
            @PathVariable Long id,
            @RequestBody(required = false) LeaveReviewRequest request) {
        return ResponseEntity.ok(leaveService.rejectLeave(id, request));
    }
}
