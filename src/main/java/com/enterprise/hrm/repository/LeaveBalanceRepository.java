package com.enterprise.hrm.repository;

import com.enterprise.hrm.entity.LeaveBalance;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface LeaveBalanceRepository extends JpaRepository<LeaveBalance, Long> {
    Optional<LeaveBalance> findByEmployeeIdAndLeaveTypeIdAndLeaveYear(Long employeeId, Long leaveTypeId, Integer leaveYear);
    List<LeaveBalance> findByEmployeeIdAndLeaveYear(Long employeeId, Integer leaveYear);
}
