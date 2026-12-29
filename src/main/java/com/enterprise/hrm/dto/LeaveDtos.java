package com.enterprise.hrm.dto;

import com.enterprise.hrm.entity.enums.LeaveStatus;
import jakarta.validation.constraints.*;

import java.time.Instant;
import java.time.LocalDate;

public class LeaveDtos {

    public record LeaveTypeRequest(
            @NotBlank @Size(max = 80) String name,
            @Size(max = 255) String description,
            @NotNull @Min(1) @Max(365) Integer defaultDaysPerYear,
            boolean paid
    ) {}

    public record LeaveTypeResponse(
            Long id,
            String name,
            String description,
            Integer defaultDaysPerYear,
            boolean paid
    ) {}

    public record LeaveBalanceResponse(
            Long id,
            Long leaveTypeId,
            String leaveTypeName,
            Integer leaveYear,
            Integer totalDays,
            Integer usedDays,
            Integer remainingDays
    ) {}

    public record LeaveApplyRequest(
            @NotNull Long leaveTypeId,
            @NotNull LocalDate startDate,
            @NotNull LocalDate endDate,
            @NotBlank @Size(max = 500) String reason
    ) {}

    public record LeaveReviewRequest(
            @Size(max = 500) String comment
    ) {}

    public record LeaveRequestResponse(
            Long id,
            Long employeeId,
            String employeeCode,
            String employeeName,
            Long leaveTypeId,
            String leaveTypeName,
            LocalDate startDate,
            LocalDate endDate,
            Integer daysCount,
            String reason,
            LeaveStatus status,
            String reviewedByName,
            String reviewComment,
            Instant reviewedAt,
            Instant createdAt
    ) {}
}
