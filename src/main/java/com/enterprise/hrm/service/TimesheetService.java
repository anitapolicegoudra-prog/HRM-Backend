package com.enterprise.hrm.service;

import com.enterprise.hrm.dto.TimesheetDtos.*;
import com.enterprise.hrm.entity.Employee;
import com.enterprise.hrm.entity.Timesheet;
import com.enterprise.hrm.entity.enums.TimesheetStatus;
import com.enterprise.hrm.exception.BadRequestException;
import com.enterprise.hrm.exception.ForbiddenException;
import com.enterprise.hrm.exception.ResourceNotFoundException;
import com.enterprise.hrm.repository.EmployeeRepository;
import com.enterprise.hrm.repository.TimesheetRepository;
import com.enterprise.hrm.security.HrmUserDetails;
import com.enterprise.hrm.security.SecurityUtils;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

@Service
public class TimesheetService {

    private final TimesheetRepository timesheetRepository;
    private final EmployeeRepository employeeRepository;

    public TimesheetService(TimesheetRepository timesheetRepository, EmployeeRepository employeeRepository) {
        this.timesheetRepository = timesheetRepository;
        this.employeeRepository = employeeRepository;
    }

    @Transactional
    public TimesheetResponse createTimesheet(TimesheetRequest req) {
        Long empId = SecurityUtils.getCurrentEmployeeId();
        Employee emp = employeeRepository.findById(empId)
                .orElseThrow(() -> new ResourceNotFoundException("Employee not found."));

        Timesheet ts = new Timesheet();
        ts.setEmployee(emp);
        ts.setWorkDate(req.workDate());
        ts.setProjectName(req.projectName().trim());
        ts.setTaskDescription(req.taskDescription().trim());
        ts.setHoursWorked(req.hoursWorked());
        ts.setStatus(TimesheetStatus.DRAFT);
        return toResponse(timesheetRepository.save(ts));
    }

    @Transactional
    public TimesheetResponse submitTimesheet(Long id) {
        Long empId = SecurityUtils.getCurrentEmployeeId();
        Timesheet ts = timesheetRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Timesheet not found."));
        if (!ts.getEmployee().getId().equals(empId)) {
            throw new ForbiddenException("You can only submit your own timesheets.");
        }
        if (ts.getStatus() != TimesheetStatus.DRAFT) {
            throw new BadRequestException("Only DRAFT timesheets can be submitted.");
        }
        ts.setStatus(TimesheetStatus.SUBMITTED);
        return toResponse(timesheetRepository.save(ts));
    }

    @Transactional(readOnly = true)
    public Page<TimesheetResponse> getMyTimesheets(Pageable pageable) {
        return timesheetRepository.findByEmployeeIdOrderByWorkDateDesc(SecurityUtils.getCurrentEmployeeId(), pageable)
                .map(this::toResponse);
    }

    @Transactional(readOnly = true)
    public Page<TimesheetResponse> getTeamTimesheets(Pageable pageable) {
        return timesheetRepository.findByEmployeeManagerIdOrderByWorkDateDesc(SecurityUtils.getCurrentEmployeeId(), pageable)
                .map(this::toResponse);
    }

    @Transactional(readOnly = true)
    public Page<TimesheetResponse> getAllTimesheets(Pageable pageable) {
        return timesheetRepository.findAllByOrderByWorkDateDesc(pageable).map(this::toResponse);
    }

    @Transactional
    public TimesheetResponse approveTimesheet(Long id, TimesheetReviewRequest req) {
        Timesheet ts = timesheetRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Timesheet not found."));
        enforceReviewAccess(ts);
        if (ts.getStatus() != TimesheetStatus.SUBMITTED) {
            throw new BadRequestException("Only SUBMITTED timesheets can be approved.");
        }
        Employee reviewer = employeeRepository.findById(SecurityUtils.getCurrentEmployeeId()).orElse(null);
        ts.setStatus(TimesheetStatus.APPROVED);
        ts.setReviewedBy(reviewer);
        ts.setReviewComment(req != null ? req.comment() : null);
        ts.setReviewedAt(Instant.now());
        return toResponse(timesheetRepository.save(ts));
    }

    @Transactional
    public TimesheetResponse rejectTimesheet(Long id, TimesheetReviewRequest req) {
        Timesheet ts = timesheetRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Timesheet not found."));
        enforceReviewAccess(ts);
        if (ts.getStatus() != TimesheetStatus.SUBMITTED) {
            throw new BadRequestException("Only SUBMITTED timesheets can be rejected.");
        }
        Employee reviewer = employeeRepository.findById(SecurityUtils.getCurrentEmployeeId()).orElse(null);
        ts.setStatus(TimesheetStatus.REJECTED);
        ts.setReviewedBy(reviewer);
        ts.setReviewComment(req != null ? req.comment() : null);
        ts.setReviewedAt(Instant.now());
        return toResponse(timesheetRepository.save(ts));
    }

    private void enforceReviewAccess(Timesheet ts) {
        HrmUserDetails current = SecurityUtils.getCurrentUser();
        if (current.hasPermission("TIMESHEET_ADMIN")) {
            return;
        }
        Employee mgr = ts.getEmployee().getManager();
        if (mgr == null || !mgr.getId().equals(current.getEmployeeId())) {
            throw new ForbiddenException("You are not authorized to review this employee's timesheet.");
        }
    }

    private TimesheetResponse toResponse(Timesheet ts) {
        return new TimesheetResponse(
                ts.getId(),
                ts.getEmployee().getId(),
                ts.getEmployee().getEmployeeCode(),
                ts.getEmployee().getFullName(),
                ts.getWorkDate(),
                ts.getProjectName(),
                ts.getTaskDescription(),
                ts.getHoursWorked(),
                ts.getStatus(),
                ts.getReviewedBy() != null ? ts.getReviewedBy().getFullName() : null,
                ts.getReviewComment(),
                ts.getReviewedAt(),
                ts.getCreatedAt()
        );
    }
}
