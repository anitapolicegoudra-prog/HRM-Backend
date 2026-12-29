package com.enterprise.hrm.repository;

import com.enterprise.hrm.entity.LeaveRequest;
import com.enterprise.hrm.entity.enums.LeaveStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;

public interface LeaveRequestRepository extends JpaRepository<LeaveRequest, Long> {
    Page<LeaveRequest> findByEmployeeIdOrderByCreatedAtDesc(Long employeeId, Pageable pageable);
    Page<LeaveRequest> findByEmployeeManagerIdOrderByCreatedAtDesc(Long managerId, Pageable pageable);
    Page<LeaveRequest> findAllByOrderByCreatedAtDesc(Pageable pageable);
    long countByStatus(LeaveStatus status);

    @Query("""
        SELECT COUNT(lr) > 0 FROM LeaveRequest lr
        WHERE lr.employee.id = :employeeId
          AND lr.status IN (com.enterprise.hrm.entity.enums.LeaveStatus.PENDING, com.enterprise.hrm.entity.enums.LeaveStatus.APPROVED)
          AND lr.startDate <= :endDate
          AND lr.endDate >= :startDate
        """)
    boolean existsOverlappingLeave(
            @Param("employeeId") Long employeeId,
            @Param("startDate") LocalDate startDate,
            @Param("endDate") LocalDate endDate);
}
