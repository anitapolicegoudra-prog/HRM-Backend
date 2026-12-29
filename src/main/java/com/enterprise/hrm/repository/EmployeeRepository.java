package com.enterprise.hrm.repository;

import com.enterprise.hrm.entity.Employee;
import com.enterprise.hrm.entity.enums.EmploymentStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface EmployeeRepository extends JpaRepository<Employee, Long> {
    Optional<Employee> findByEmployeeCodeIgnoreCase(String employeeCode);
    Optional<Employee> findByEmailIgnoreCase(String email);
    boolean existsByEmployeeCodeIgnoreCase(String employeeCode);
    boolean existsByEmailIgnoreCase(String email);
    List<Employee> findByManagerId(Long managerId);
    long countByEmploymentStatus(EmploymentStatus status);
    boolean existsByDepartmentId(Long departmentId);
    boolean existsByDesignationId(Long designationId);
    boolean existsByOfficeLocationId(Long locationId);
    boolean existsByShiftId(Long shiftId);

    @Query("""
        SELECT e FROM Employee e
        LEFT JOIN e.department d
        LEFT JOIN e.designation des
        LEFT JOIN e.officeLocation loc
        WHERE (:search IS NULL OR LOWER(e.fullName) LIKE LOWER(CONCAT('%', :search, '%'))
               OR LOWER(e.employeeCode) LIKE LOWER(CONCAT('%', :search, '%'))
               OR LOWER(e.email) LIKE LOWER(CONCAT('%', :search, '%')))
          AND (:departmentId IS NULL OR d.id = :departmentId)
          AND (:designationId IS NULL OR des.id = :designationId)
          AND (:locationId IS NULL OR loc.id = :locationId)
          AND (:status IS NULL OR e.employmentStatus = :status)
        """)
    Page<Employee> searchEmployees(
            @Param("search") String search,
            @Param("departmentId") Long departmentId,
            @Param("designationId") Long designationId,
            @Param("locationId") Long locationId,
            @Param("status") EmploymentStatus status,
            Pageable pageable);
}
