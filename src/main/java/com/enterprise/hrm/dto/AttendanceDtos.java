package com.enterprise.hrm.dto;

import com.enterprise.hrm.entity.enums.AttendanceStatus;
import jakarta.validation.constraints.NotNull;

import java.time.Instant;
import java.time.LocalDate;

public class AttendanceDtos {

    public record AttendanceResponse(
            Long id,
            Long employeeId,
            String employeeCode,
            String employeeName,
            LocalDate attendanceDate,
            Instant checkInTime,
            Instant checkOutTime,
            String shiftName,
            Long workingMinutes,
            Long lateMinutes,
            AttendanceStatus status,
            String remarks
    ) {}

    public record AdminAttendanceUpdateRequest(
            @NotNull AttendanceStatus status,
            String remarks
    ) {}
}
