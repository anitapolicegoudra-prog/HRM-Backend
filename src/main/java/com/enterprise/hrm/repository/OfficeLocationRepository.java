package com.enterprise.hrm.repository;

import com.enterprise.hrm.entity.OfficeLocation;
import org.springframework.data.jpa.repository.JpaRepository;

public interface OfficeLocationRepository extends JpaRepository<OfficeLocation, Long> {
    boolean existsByLocationNameIgnoreCase(String locationName);
    boolean existsByLocationNameIgnoreCaseAndIdNot(String locationName, Long id);
}
