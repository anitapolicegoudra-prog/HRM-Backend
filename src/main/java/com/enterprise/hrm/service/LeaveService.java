package com.enterprise.hrm.service;

import com.enterprise.hrm.dto.LeaveDtos.*;
import com.enterprise.hrm.entity.*;
import com.enterprise.hrm.entity.enums.LeaveStatus;
import com.enterprise.hrm.exception.*;
import com.enterprise.hrm.repository.*;
import com.enterprise.hrm.security.HrmUserDetails;
import com.enterprise.hrm.security.SecurityUtils;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;

@Service
public class LeaveService {

    private final LeaveTypeRepository leaveTypeRepository;
    private final LeaveBalanceRepository leaveBalanceRepository;
    private final LeaveRequestRepository leaveRequestRepository;
    private final EmployeeRepository employeeRepository;

    public LeaveService(
            LeaveTypeRepository leaveTypeRepository,
            LeaveBalanceRepository leaveBalanceRepository,
            LeaveRequestRepository leaveRequestRepository,
            EmployeeRepository employeeRepository) {
        this.leaveTypeRepository = leaveTypeRepository;
        this.leaveBalanceRepository = leaveBalanceRepository;
        this.leaveRequestRepository = leaveRequestRepository;
        this.employeeRepository = employeeRepository;
    }

    @Transactional(readOnly = true)
    public List<LeaveTypeResponse> getLeaveTypes() {
        return leaveTypeRepository.findAll().stream()
                .map(lt -> new LeaveTypeResponse(lt.getId(), lt.getName(), lt.getDescription(), lt.getDefaultDaysPerYear(), lt.isPaid()))
                .toList();
    }

    @Transactional
    public LeaveTypeResponse createLeaveType(LeaveTypeRequest req) {
        if (leaveTypeRepository.existsByNameIgnoreCase(req.name().trim())) {
            throw new ConflictException("Leave type already exists.");
        }
        LeaveType lt = new LeaveType();
        lt.setName(req.name().trim());
        lt.setDescription(req.description());
        lt.setDefaultDaysPerYear(req.defaultDaysPerYear());
        lt.setPaid(req.paid());
        lt = leaveTypeRepository.save(lt);
        return new LeaveTypeResponse(lt.getId(), lt.getName(), lt.getDescription(), lt.getDefaultDaysPerYear(), lt.isPaid());
    }

    @Transactional(readOnly = true)
    public List<LeaveBalanceResponse> getMyBalances() {
        Long empId = SecurityUtils.getCurrentEmployeeId();
        int year = LocalDate.now().getYear();
        return leaveBalanceRepository.findByEmployeeIdAndLeaveYear(empId, year).stream()
                .map(b -> new LeaveBalanceResponse(
                        b.getId(), b.getLeaveType().getId(), b.getLeaveType().getName(),
                        b.getLeaveYear(), b.getTotalDays(), b.getUsedDays(), b.getRemainingDays()))
                .toList();
    }

    @Transactional
    public LeaveRequestResponse applyLeave(LeaveApplyRequest req) {
        if (req.endDate().isBefore(req.startDate())) {
            throw new BadRequestException("End date cannot be before start date.");
        }
        Long empId = SecurityUtils.getCurrentEmployeeId();
        Employee emp = employeeRepository.findById(empId)
                .orElseThrow(() -> new ResourceNotFoundException("Employee not found."));
        LeaveType lt = leaveTypeRepository.findById(req.leaveTypeId())
                .orElseThrow(() -> new ResourceNotFoundException("Leave type not found."));

        if (leaveRequestRepository.existsOverlappingLeave(empId, req.startDate(), req.endDate())) {
            throw new ConflictException("You already have an overlapping leave request for these dates.");
        }

        int days = (int) ChronoUnit.DAYS.between(req.startDate(), req.endDate()) + 1;
        int year = req.startDate().getYear();

        LeaveBalance balance = leaveBalanceRepository
                .findByEmployeeIdAndLeaveTypeIdAndLeaveYear(empId, lt.getId(), year)
                .orElseThrow(() -> new BadRequestException("No leave balance configured for " + lt.getName() + " in " + year));

        if (balance.getRemainingDays() < days) {
            throw new BadRequestException("Insufficient leave balance. Remaining: " + balance.getRemainingDays() + ", Requested: " + days);
        }

        LeaveRequest lr = new LeaveRequest();
        lr.setEmployee(emp);
        lr.setLeaveType(lt);
        lr.setStartDate(req.startDate());
        lr.setEndDate(req.endDate());
        lr.setDaysCount(days);
        lr.setReason(req.reason().trim());
        lr.setStatus(LeaveStatus.PENDING);

        return toResponse(leaveRequestRepository.save(lr));
    }

    @Transactional
    public LeaveRequestResponse cancelLeave(Long id) {
        Long empId = SecurityUtils.getCurrentEmployeeId();
        LeaveRequest lr = leaveRequestRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Leave request not found."));
        if (!lr.getEmployee().getId().equals(empId)) {
            throw new ForbiddenException("You can only cancel your own leave requests.");
        }
        if (lr.getStatus() != LeaveStatus.PENDING) {
            throw new BadRequestException("Only PENDING leave requests can be cancelled.");
        }
        lr.setStatus(LeaveStatus.CANCELLED);
        return toResponse(leaveRequestRepository.save(lr));
    }

    @Transactional(readOnly = true)
    public Page<LeaveRequestResponse> getMyLeaves(Pageable pageable) {
        return leaveRequestRepository.findByEmployeeIdOrderByCreatedAtDesc(SecurityUtils.getCurrentEmployeeId(), pageable)
                .map(this::toResponse);
    }

    @Transactional(readOnly = true)
    public Page<LeaveRequestResponse> getTeamLeaves(Pageable pageable) {
        return leaveRequestRepository.findByEmployeeManagerIdOrderByCreatedAtDesc(SecurityUtils.getCurrentEmployeeId(), pageable)
                .map(this::toResponse);
    }

    @Transactional(readOnly = true)
    public Page<LeaveRequestResponse> getAllLeaves(Pageable pageable) {
        return leaveRequestRepository.findAllByOrderByCreatedAtDesc(pageable).map(this::toResponse);
    }

    @Transactional
    public LeaveRequestResponse approveLeave(Long id, LeaveReviewRequest req) {
        LeaveRequest lr = leaveRequestRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Leave request not found."));
        enforceReviewAccess(lr);
        if (lr.getStatus() != LeaveStatus.PENDING) {
            throw new BadRequestException("Only PENDING leave requests can be approved.");
        }

        int year = lr.getStartDate().getYear();
        LeaveBalance balance = leaveBalanceRepository
                .findByEmployeeIdAndLeaveTypeIdAndLeaveYear(lr.getEmployee().getId(), lr.getLeaveType().getId(), year)
                .orElseThrow(() -> new BadRequestException("Leave balance record not found."));

        if (balance.getRemainingDays() < lr.getDaysCount()) {
            throw new BadRequestException("Employee no longer has sufficient leave balance.");
        }

        balance.setUsedDays(balance.getUsedDays() + lr.getDaysCount());
        leaveBalanceRepository.save(balance);

        Employee reviewer = employeeRepository.findById(SecurityUtils.getCurrentEmployeeId()).orElse(null);
        lr.setStatus(LeaveStatus.APPROVED);
        lr.setReviewedBy(reviewer);
        lr.setReviewComment(req != null ? req.comment() : null);
        lr.setReviewedAt(Instant.now());
        return toResponse(leaveRequestRepository.save(lr));
    }

    @Transactional
    public LeaveRequestResponse rejectLeave(Long id, LeaveReviewRequest req) {
        LeaveRequest lr = leaveRequestRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Leave request not found."));
        enforceReviewAccess(lr);
        if (lr.getStatus() != LeaveStatus.PENDING) {
            throw new BadRequestException("Only PENDING leave requests can be rejected.");
        }
        Employee reviewer = employeeRepository.findById(SecurityUtils.getCurrentEmployeeId()).orElse(null);
        lr.setStatus(LeaveStatus.REJECTED);
        lr.setReviewedBy(reviewer);
        lr.setReviewComment(req != null ? req.comment() : null);
        lr.setReviewedAt(Instant.now());
        return toResponse(leaveRequestRepository.save(lr));
    }

    private void enforceReviewAccess(LeaveRequest lr) {
        HrmUserDetails current = SecurityUtils.getCurrentUser();
        if (current.hasPermission("LEAVE_ADMIN")) {
            return;
        }
        Employee mgr = lr.getEmployee().getManager();
        if (mgr == null || !mgr.getId().equals(current.getEmployeeId())) {
            throw new ForbiddenException("You are not authorized to review this employee's leave request.");
        }
    }

    private LeaveRequestResponse toResponse(LeaveRequest lr) {
        return new LeaveRequestResponse(
                lr.getId(),
                lr.getEmployee().getId(),
                lr.getEmployee().getEmployeeCode(),
                lr.getEmployee().getFullName(),
                lr.getLeaveType().getId(),
                lr.getLeaveType().getName(),
                lr.getStartDate(),
                lr.getEndDate(),
                lr.getDaysCount(),
                lr.getReason(),
                lr.getStatus(),
                lr.getReviewedBy() != null ? lr.getReviewedBy().getFullName() : null,
                lr.getReviewComment(),
                lr.getReviewedAt(),
                lr.getCreatedAt()
        );
    }
}
