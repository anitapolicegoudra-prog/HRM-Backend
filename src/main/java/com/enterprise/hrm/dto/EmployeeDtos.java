package com.enterprise.hrm.dto;

import com.enterprise.hrm.entity.enums.EmploymentStatus;
import com.enterprise.hrm.entity.enums.EmploymentType;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

public class EmployeeDtos {

    public record CreateEmployeeRequest(
            @NotBlank @Size(max = 30) String employeeCode,
            @NotBlank @Size(max = 120) String fullName,
            @NotBlank @Email @Size(max = 150) String email,
            @NotBlank @Size(max = 20) String phone,
            Long departmentId,
            Long designationId,
            Long officeLocationId,
            Long managerId,
            Long shiftId,
            @NotNull LocalDate joiningDate,
            @NotNull EmploymentType employmentType,
            @DecimalMin("0.00") BigDecimal basicSalary
    ) {}

    public record UpdateEmployeeRequest(
            @NotBlank @Size(max = 120) String fullName,
            @NotBlank @Size(max = 20) String phone,
            Long departmentId,
            Long designationId,
            Long officeLocationId,
            Long managerId,
            Long shiftId,
            @NotNull LocalDate joiningDate,
            @NotNull EmploymentType employmentType,
            @DecimalMin("0.00") BigDecimal basicSalary
    ) {}

    public record UpdatePhoneRequest(
            @NotBlank @Size(max = 20) String phone
    ) {}

    public record UpdateEmployeeStatusRequest(
            @NotNull EmploymentStatus status
    ) {}

    public record EmployeeResponse(
            Long id,
            String employeeCode,
            String fullName,
            String email,
            String phone,
            Long departmentId,
            String departmentName,
            Long designationId,
            String designationName,
            Long officeLocationId,
            String officeLocationName,
            Long managerId,
            String managerName,
            Long shiftId,
            String shiftName,
            LocalDate joiningDate,
            EmploymentType employmentType,
            EmploymentStatus employmentStatus,
            BigDecimal basicSalary,
            Instant createdAt,
            Instant updatedAt,
            String invitationToken
    ) {}
}
