package com.enterprise.hrm.controller;

import com.enterprise.hrm.dto.AttendanceDtos.*;
import com.enterprise.hrm.service.AttendanceService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/attendance")
public class AttendanceController {

    private final AttendanceService attendanceService;

    public AttendanceController(AttendanceService attendanceService) {
        this.attendanceService = attendanceService;
    }

    @PostMapping("/check-in")
    @PreAuthorize("hasAuthority('ATTENDANCE_SELF')")
    public ResponseEntity<AttendanceResponse> checkIn() {
        return ResponseEntity.ok(attendanceService.checkIn());
    }

    @PostMapping("/check-out")
    @PreAuthorize("hasAuthority('ATTENDANCE_SELF')")
    public ResponseEntity<AttendanceResponse> checkOut() {
        return ResponseEntity.ok(attendanceService.checkOut());
    }

    @GetMapping("/me")
    @PreAuthorize("hasAuthority('ATTENDANCE_SELF')")
    public ResponseEntity<Page<AttendanceResponse>> myAttendance(@PageableDefault(size = 20) Pageable pageable) {
        return ResponseEntity.ok(attendanceService.getMyAttendance(pageable));
    }

    @GetMapping("/me/monthly")
    @PreAuthorize("hasAuthority('ATTENDANCE_SELF')")
    public ResponseEntity<List<AttendanceResponse>> myMonthly(
            @RequestParam int year,
            @RequestParam int month) {
        return ResponseEntity.ok(attendanceService.getMyMonthlyAttendance(year, month));
    }

    @GetMapping("/team")
    @PreAuthorize("hasAuthority('ATTENDANCE_TEAM_VIEW')")
    public ResponseEntity<Page<AttendanceResponse>> teamAttendance(@PageableDefault(size = 20) Pageable pageable) {
        return ResponseEntity.ok(attendanceService.getTeamAttendance(pageable));
    }

    @GetMapping("/admin")
    @PreAuthorize("hasAuthority('ATTENDANCE_ADMIN')")
    public ResponseEntity<Page<AttendanceResponse>> allAttendance(@PageableDefault(size = 20) Pageable pageable) {
        return ResponseEntity.ok(attendanceService.getAllAttendance(pageable));
    }

    @PutMapping("/admin/{id}")
    @PreAuthorize("hasAuthority('ATTENDANCE_ADMIN')")
    public ResponseEntity<AttendanceResponse> updateAttendance(
            @PathVariable Long id,
            @Valid @RequestBody AdminAttendanceUpdateRequest request) {
        return ResponseEntity.ok(attendanceService.updateAttendance(id, request));
    }
}
