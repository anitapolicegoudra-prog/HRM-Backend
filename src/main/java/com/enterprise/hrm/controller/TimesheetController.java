package com.enterprise.hrm.controller;

import com.enterprise.hrm.dto.TimesheetDtos.*;
import com.enterprise.hrm.service.TimesheetService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/timesheets")
public class TimesheetController {

    private final TimesheetService timesheetService;

    public TimesheetController(TimesheetService timesheetService) {
        this.timesheetService = timesheetService;
    }

    @PostMapping
    @PreAuthorize("hasAuthority('TIMESHEET_SELF')")
    public ResponseEntity<TimesheetResponse> create(@Valid @RequestBody TimesheetRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(timesheetService.createTimesheet(request));
    }

    @PostMapping("/{id}/submit")
    @PreAuthorize("hasAuthority('TIMESHEET_SELF')")
    public ResponseEntity<TimesheetResponse> submit(@PathVariable Long id) {
        return ResponseEntity.ok(timesheetService.submitTimesheet(id));
    }

    @GetMapping("/me")
    @PreAuthorize("hasAuthority('TIMESHEET_SELF')")
    public ResponseEntity<Page<TimesheetResponse>> myTimesheets(@PageableDefault(size = 20) Pageable pageable) {
        return ResponseEntity.ok(timesheetService.getMyTimesheets(pageable));
    }

    @GetMapping("/team")
    @PreAuthorize("hasAuthority('TIMESHEET_TEAM_REVIEW')")
    public ResponseEntity<Page<TimesheetResponse>> teamTimesheets(@PageableDefault(size = 20) Pageable pageable) {
        return ResponseEntity.ok(timesheetService.getTeamTimesheets(pageable));
    }

    @GetMapping("/admin")
    @PreAuthorize("hasAuthority('TIMESHEET_ADMIN')")
    public ResponseEntity<Page<TimesheetResponse>> allTimesheets(@PageableDefault(size = 20) Pageable pageable) {
        return ResponseEntity.ok(timesheetService.getAllTimesheets(pageable));
    }

    @PostMapping("/{id}/approve")
    @PreAuthorize("hasAuthority('TIMESHEET_TEAM_REVIEW') or hasAuthority('TIMESHEET_ADMIN')")
    public ResponseEntity<TimesheetResponse> approve(
            @PathVariable Long id,
            @RequestBody(required = false) TimesheetReviewRequest request) {
        return ResponseEntity.ok(timesheetService.approveTimesheet(id, request));
    }

    @PostMapping("/{id}/reject")
    @PreAuthorize("hasAuthority('TIMESHEET_TEAM_REVIEW') or hasAuthority('TIMESHEET_ADMIN')")
    public ResponseEntity<TimesheetResponse> reject(
            @PathVariable Long id,
            @RequestBody(required = false) TimesheetReviewRequest request) {
        return ResponseEntity.ok(timesheetService.rejectTimesheet(id, request));
    }
}
