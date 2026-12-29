package com.enterprise.hrm.dto;

import jakarta.validation.constraints.*;

import java.time.Instant;
import java.time.LocalTime;

public class OrganizationDtos {

    public record DepartmentRequest(
            @NotBlank @Size(max = 100) String name,
            @Size(max = 500) String description,
            Long headEmployeeId
    ) {}

    public record DepartmentResponse(
            Long id,
            String name,
            String description,
            Long headEmployeeId,
            String headEmployeeName,
            Instant createdAt,
            Instant updatedAt
    ) {}

    public record DesignationRequest(
            @NotBlank @Size(max = 100) String name,
            @Size(max = 500) String description
    ) {}

    public record DesignationResponse(
            Long id,
            String name,
            String description,
            Instant createdAt,
            Instant updatedAt
    ) {}

    public record OfficeLocationRequest(
            @NotBlank @Size(max = 120) String locationName,
            @NotBlank @Size(max = 200) String street,
            @NotBlank @Size(max = 100) String city,
            @NotBlank @Size(max = 100) String regionState
    ) {}

    public record OfficeLocationResponse(
            Long id,
            String locationName,
            String street,
            String city,
            String regionState,
            Instant createdAt,
            Instant updatedAt
    ) {}

    public record ShiftRequest(
            @NotBlank @Size(max = 100) String shiftName,
            @NotNull LocalTime startTime,
            @NotNull LocalTime endTime,
            @NotNull @Min(0) @Max(30) Integer graceMinutes
    ) {}

    public record ShiftResponse(
            Long id,
            String shiftName,
            LocalTime startTime,
            LocalTime endTime,
            Integer graceMinutes,
            long durationMinutes,
            Instant createdAt,
            Instant updatedAt
    ) {}
}
