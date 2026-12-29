package com.enterprise.hrm.dto;

import com.enterprise.hrm.entity.enums.PayrollStatus;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.time.Instant;

public class PayrollDtos {

    public record GeneratePayrollRequest(
            @NotNull Long employeeId,
            @NotBlank @Pattern(regexp = "^\\d{4}-\\d{2}$", message = "Month must be in YYYY-MM format") String payrollMonth,
            @NotNull @DecimalMin("0.00") BigDecimal basicSalary,
            @NotNull @DecimalMin("0.00") BigDecimal allowances,
            @NotNull @DecimalMin("0.00") BigDecimal deductions
    ) {}

    public record PayrollResponse(
            Long id,
            Long employeeId,
            String employeeCode,
            String employeeName,
            String departmentName,
            String payrollMonth,
            BigDecimal basicSalary,
            BigDecimal allowances,
            BigDecimal deductions,
            BigDecimal grossSalary,
            BigDecimal netSalary,
            PayrollStatus paymentStatus,
            Instant paidAt,
            Instant createdAt,
            Instant updatedAt
    ) {}
}
