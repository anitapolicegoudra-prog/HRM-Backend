package com.enterprise.hrm.dto;

import com.enterprise.hrm.entity.enums.TimesheetStatus;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

public class TimesheetDtos {

    public record TimesheetRequest(
            @NotNull LocalDate workDate,
            @NotBlank @Size(max = 150) String projectName,
            @NotBlank @Size(max = 500) String taskDescription,
            @NotNull @DecimalMin("0.25") @DecimalMax("24.00") BigDecimal hoursWorked
    ) {}

    public record TimesheetReviewRequest(
            @Size(max = 500) String comment
    ) {}

    public record TimesheetResponse(
            Long id,
            Long employeeId,
            String employeeCode,
            String employeeName,
            LocalDate workDate,
            String projectName,
            String taskDescription,
            BigDecimal hoursWorked,
            TimesheetStatus status,
            String reviewedByName,
            String reviewComment,
            Instant reviewedAt,
            Instant createdAt
    ) {}
}
