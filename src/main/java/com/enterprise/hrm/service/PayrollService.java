package com.enterprise.hrm.service;

import com.enterprise.hrm.dto.PayrollDtos.*;
import com.enterprise.hrm.entity.Employee;
import com.enterprise.hrm.entity.Payroll;
import com.enterprise.hrm.entity.enums.PayrollStatus;
import com.enterprise.hrm.exception.*;
import com.enterprise.hrm.repository.EmployeeRepository;
import com.enterprise.hrm.repository.PayrollRepository;
import com.enterprise.hrm.security.HrmUserDetails;
import com.enterprise.hrm.security.SecurityUtils;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;

@Service
public class PayrollService {

    private final PayrollRepository payrollRepository;
    private final EmployeeRepository employeeRepository;

    public PayrollService(PayrollRepository payrollRepository, EmployeeRepository employeeRepository) {
        this.payrollRepository = payrollRepository;
        this.employeeRepository = employeeRepository;
    }

    @Transactional
    public PayrollResponse generateOrUpdateDraft(GeneratePayrollRequest req) {
        Employee emp = employeeRepository.findById(req.employeeId())
                .orElseThrow(() -> new ResourceNotFoundException("Employee not found."));

        Payroll payroll = payrollRepository.findByEmployeeIdAndPayrollMonth(emp.getId(), req.payrollMonth())
                .orElseGet(Payroll::new);

        if (payroll.getId() != null && payroll.getPaymentStatus() != PayrollStatus.DRAFT) {
            throw new ConflictException("Payroll for " + req.payrollMonth() + " is already " + payroll.getPaymentStatus() + " and cannot be modified.");
        }

        BigDecimal gross = req.basicSalary().add(req.allowances());
        BigDecimal net = gross.subtract(req.deductions());
        if (net.compareTo(BigDecimal.ZERO) < 0) {
            throw new BadRequestException("Net salary cannot be negative.");
        }

        payroll.setEmployee(emp);
        payroll.setPayrollMonth(req.payrollMonth());
        payroll.setBasicSalary(req.basicSalary());
        payroll.setAllowances(req.allowances());
        payroll.setDeductions(req.deductions());
        payroll.setGrossSalary(gross);
        payroll.setNetSalary(net);
        payroll.setPaymentStatus(PayrollStatus.DRAFT);
        payroll.setPaidAt(null);

        return toResponse(payrollRepository.save(payroll));
    }

    @Transactional
    public PayrollResponse processPayroll(Long id) {
        Payroll payroll = payrollRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Payroll record not found."));
        if (payroll.getPaymentStatus() != PayrollStatus.DRAFT) {
            throw new BadRequestException("Only DRAFT payroll records can be processed.");
        }
        payroll.setPaymentStatus(PayrollStatus.PROCESSED);
        return toResponse(payrollRepository.save(payroll));
    }

    @Transactional
    public PayrollResponse markAsPaid(Long id) {
        Payroll payroll = payrollRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Payroll record not found."));
        if (payroll.getPaymentStatus() != PayrollStatus.PROCESSED) {
            throw new BadRequestException("Only PROCESSED payroll records can be marked as PAID.");
        }
        payroll.setPaymentStatus(PayrollStatus.PAID);
        payroll.setPaidAt(Instant.now());
        return toResponse(payrollRepository.save(payroll));
    }

    @Transactional(readOnly = true)
    public Page<PayrollResponse> getMyPayroll(Pageable pageable) {
        return payrollRepository.findByEmployeeIdOrderByPayrollMonthDesc(SecurityUtils.getCurrentEmployeeId(), pageable)
                .map(this::toResponse);
    }

    @Transactional(readOnly = true)
    public Page<PayrollResponse> getAllPayroll(String month, Pageable pageable) {
        if (month != null && !month.isBlank()) {
            return payrollRepository.findByPayrollMonthOrderByEmployeeFullNameAsc(month.trim(), pageable)
                    .map(this::toResponse);
        }
        return payrollRepository.findAllByOrderByPayrollMonthDesc(pageable).map(this::toResponse);
    }

    @Transactional(readOnly = true)
    public PayrollResponse getPayrollById(Long id) {
        Payroll payroll = payrollRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Payroll record not found."));
        HrmUserDetails current = SecurityUtils.getCurrentUser();
        if (!current.hasPermission("PAYROLL_VIEW")
                && !payroll.getEmployee().getId().equals(current.getEmployeeId())) {
            throw new ForbiddenException("You are not authorized to view this payroll record.");
        }
        return toResponse(payroll);
    }

    private PayrollResponse toResponse(Payroll p) {
        return new PayrollResponse(
                p.getId(),
                p.getEmployee().getId(),
                p.getEmployee().getEmployeeCode(),
                p.getEmployee().getFullName(),
                p.getEmployee().getDepartment() != null ? p.getEmployee().getDepartment().getName() : null,
                p.getPayrollMonth(),
                p.getBasicSalary(),
                p.getAllowances(),
                p.getDeductions(),
                p.getGrossSalary(),
                p.getNetSalary(),
                p.getPaymentStatus(),
                p.getPaidAt(),
                p.getCreatedAt(),
                p.getUpdatedAt()
        );
    }
}
