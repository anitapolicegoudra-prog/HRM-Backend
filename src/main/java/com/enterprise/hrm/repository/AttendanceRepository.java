package com.enterprise.hrm.repository;

import com.enterprise.hrm.entity.Attendance;
import com.enterprise.hrm.entity.enums.AttendanceStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface AttendanceRepository extends JpaRepository<Attendance, Long> {
    Optional<Attendance> findByEmployeeIdAndAttendanceDate(Long employeeId, LocalDate attendanceDate);
    Page<Attendance> findByEmployeeIdOrderByAttendanceDateDesc(Long employeeId, Pageable pageable);
    List<Attendance> findByEmployeeIdAndAttendanceDateBetweenOrderByAttendanceDateAsc(Long employeeId, LocalDate start, LocalDate end);
    Page<Attendance> findByEmployeeManagerIdOrderByAttendanceDateDesc(Long managerId, Pageable pageable);
    Page<Attendance> findAllByOrderByAttendanceDateDesc(Pageable pageable);
    long countByAttendanceDateAndStatus(LocalDate date, AttendanceStatus status);
    long countByAttendanceDate(LocalDate date);
}
