package com.enterprise.hrm.service;

import com.enterprise.hrm.dto.AttendanceDtos.*;
import com.enterprise.hrm.entity.Attendance;
import com.enterprise.hrm.entity.Employee;
import com.enterprise.hrm.entity.Shift;
import com.enterprise.hrm.entity.enums.AttendanceStatus;
import com.enterprise.hrm.exception.BadRequestException;
import com.enterprise.hrm.exception.ConflictException;
import com.enterprise.hrm.exception.ResourceNotFoundException;
import com.enterprise.hrm.repository.AttendanceRepository;
import com.enterprise.hrm.repository.EmployeeRepository;
import com.enterprise.hrm.security.SecurityUtils;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.*;
import java.util.List;

@Service
public class AttendanceService {

    private static final ZoneId IST = ZoneId.of("Asia/Kolkata");

    private final AttendanceRepository attendanceRepository;
    private final EmployeeRepository employeeRepository;

    public AttendanceService(AttendanceRepository attendanceRepository, EmployeeRepository employeeRepository) {
        this.attendanceRepository = attendanceRepository;
        this.employeeRepository = employeeRepository;
    }

    @Transactional
    public AttendanceResponse checkIn() {
        Long empId = SecurityUtils.getCurrentEmployeeId();
        Employee emp = employeeRepository.findById(empId)
                .orElseThrow(() -> new ResourceNotFoundException("Employee not found."));

        LocalDate today = LocalDate.now(IST);
        if (attendanceRepository.findByEmployeeIdAndAttendanceDate(empId, today).isPresent()) {
            throw new ConflictException("You have already checked in today.");
        }

        Instant now = Instant.now();
        ZonedDateTime nowIst = now.atZone(IST);
        Shift shift = emp.getShift();

        long lateMinutes = 0;
        AttendanceStatus status = AttendanceStatus.PRESENT;

        if (shift != null) {
            ZonedDateTime shiftStart = ZonedDateTime.of(today, shift.getStartTime(), IST);
            ZonedDateTime graceEnd = shiftStart.plusMinutes(shift.getGraceMinutes());
            if (nowIst.isAfter(graceEnd)) {
                lateMinutes = Duration.between(shiftStart, nowIst).toMinutes();
                status = AttendanceStatus.LATE;
            }
        }

        Attendance att = new Attendance();
        att.setEmployee(emp);
        att.setAttendanceDate(today);
        att.setCheckInTime(now);
        att.setShift(shift);
        att.setLateMinutes(lateMinutes);
        att.setWorkingMinutes(0L);
        att.setStatus(status);

        return toResponse(attendanceRepository.save(att));
    }

    @Transactional
    public AttendanceResponse checkOut() {
        Long empId = SecurityUtils.getCurrentEmployeeId();
        LocalDate today = LocalDate.now(IST);
        Attendance att = attendanceRepository.findByEmployeeIdAndAttendanceDate(empId, today)
                .orElseThrow(() -> new BadRequestException("No check-in record found for today."));

        if (att.getCheckOutTime() != null) {
            throw new ConflictException("You have already checked out today.");
        }

        Instant now = Instant.now();
        att.setCheckOutTime(now);
        long worked = Duration.between(att.getCheckInTime(), now).toMinutes();
        att.setWorkingMinutes(Math.max(0, worked));

        if (att.getShift() != null) {
            long shiftDuration = OrganizationService.calculateShiftDurationMinutes(
                    att.getShift().getStartTime(), att.getShift().getEndTime());
            if (worked < shiftDuration / 2) {
                att.setStatus(AttendanceStatus.HALF_DAY);
            }
        }

        return toResponse(attendanceRepository.save(att));
    }

    @Transactional(readOnly = true)
    public Page<AttendanceResponse> getMyAttendance(Pageable pageable) {
        Long empId = SecurityUtils.getCurrentEmployeeId();
        return attendanceRepository.findByEmployeeIdOrderByAttendanceDateDesc(empId, pageable)
                .map(this::toResponse);
    }

    @Transactional(readOnly = true)
    public List<AttendanceResponse> getMyMonthlyAttendance(int year, int month) {
        Long empId = SecurityUtils.getCurrentEmployeeId();
        YearMonth ym = YearMonth.of(year, month);
        return attendanceRepository.findByEmployeeIdAndAttendanceDateBetweenOrderByAttendanceDateAsc(
                        empId, ym.atDay(1), ym.atEndOfMonth())
                .stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public Page<AttendanceResponse> getTeamAttendance(Pageable pageable) {
        Long managerId = SecurityUtils.getCurrentEmployeeId();
        return attendanceRepository.findByEmployeeManagerIdOrderByAttendanceDateDesc(managerId, pageable)
                .map(this::toResponse);
    }

    @Transactional(readOnly = true)
    public Page<AttendanceResponse> getAllAttendance(Pageable pageable) {
        return attendanceRepository.findAllByOrderByAttendanceDateDesc(pageable)
                .map(this::toResponse);
    }

    @Transactional
    public AttendanceResponse updateAttendance(Long id, AdminAttendanceUpdateRequest req) {
        Attendance att = attendanceRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Attendance record not found."));
        att.setStatus(req.status());
        att.setRemarks(req.remarks());
        return toResponse(attendanceRepository.save(att));
    }

    private AttendanceResponse toResponse(Attendance a) {
        return new AttendanceResponse(
                a.getId(),
                a.getEmployee().getId(),
                a.getEmployee().getEmployeeCode(),
                a.getEmployee().getFullName(),
                a.getAttendanceDate(),
                a.getCheckInTime(),
                a.getCheckOutTime(),
                a.getShift() != null ? a.getShift().getShiftName() : null,
                a.getWorkingMinutes(),
                a.getLateMinutes(),
                a.getStatus(),
                a.getRemarks()
        );
    }
}
