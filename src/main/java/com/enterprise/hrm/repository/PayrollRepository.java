package com.enterprise.hrm.repository;

import com.enterprise.hrm.entity.Payroll;
import com.enterprise.hrm.entity.enums.PayrollStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface PayrollRepository extends JpaRepository<Payroll, Long> {
    Optional<Payroll> findByEmployeeIdAndPayrollMonth(Long employeeId, String payrollMonth);
    Page<Payroll> findByEmployeeIdOrderByPayrollMonthDesc(Long employeeId, Pageable pageable);
    Page<Payroll> findByPayrollMonthOrderByEmployeeFullNameAsc(String payrollMonth, Pageable pageable);
    Page<Payroll> findAllByOrderByPayrollMonthDesc(Pageable pageable);
    List<Payroll> findByPayrollMonth(String payrollMonth);
    long countByPaymentStatus(PayrollStatus status);
}
