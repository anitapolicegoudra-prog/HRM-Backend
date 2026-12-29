package com.enterprise.hrm.repository;

import com.enterprise.hrm.entity.Timesheet;
import com.enterprise.hrm.entity.enums.TimesheetStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TimesheetRepository extends JpaRepository<Timesheet, Long> {
    Page<Timesheet> findByEmployeeIdOrderByWorkDateDesc(Long employeeId, Pageable pageable);
    Page<Timesheet> findByEmployeeManagerIdOrderByWorkDateDesc(Long managerId, Pageable pageable);
    Page<Timesheet> findAllByOrderByWorkDateDesc(Pageable pageable);
    long countByStatus(TimesheetStatus status);
}
