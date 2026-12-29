package com.enterprise.hrm.repository;

import com.enterprise.hrm.entity.Shift;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ShiftRepository extends JpaRepository<Shift, Long> {
    boolean existsByShiftNameIgnoreCase(String shiftName);
    boolean existsByShiftNameIgnoreCaseAndIdNot(String shiftName, Long id);
}
