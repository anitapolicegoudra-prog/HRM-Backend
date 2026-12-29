package com.enterprise.hrm.service;

import com.enterprise.hrm.dto.OrganizationDtos.*;
import com.enterprise.hrm.entity.*;
import com.enterprise.hrm.exception.*;
import com.enterprise.hrm.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.LocalTime;
import java.util.List;

@Service
public class OrganizationService {

    private final DepartmentRepository departmentRepository;
    private final DesignationRepository designationRepository;
    private final OfficeLocationRepository officeLocationRepository;
    private final ShiftRepository shiftRepository;
    private final EmployeeRepository employeeRepository;

    public OrganizationService(
            DepartmentRepository departmentRepository,
            DesignationRepository designationRepository,
            OfficeLocationRepository officeLocationRepository,
            ShiftRepository shiftRepository,
            EmployeeRepository employeeRepository) {
        this.departmentRepository = departmentRepository;
        this.designationRepository = designationRepository;
        this.officeLocationRepository = officeLocationRepository;
        this.shiftRepository = shiftRepository;
        this.employeeRepository = employeeRepository;
    }

    // --- Departments ---
    @Transactional(readOnly = true)
    public List<DepartmentResponse> getAllDepartments(String search) {
        List<Department> list = (search != null && !search.isBlank())
                ? departmentRepository.findByNameContainingIgnoreCase(search.trim())
                : departmentRepository.findAll();
        return list.stream().map(this::toDeptResponse).toList();
    }

    @Transactional
    public DepartmentResponse createDepartment(DepartmentRequest req) {
        String name = req.name().trim();
        if (departmentRepository.existsByNameIgnoreCase(name)) {
            throw new ConflictException("Department name already exists.");
        }
        Department dept = new Department();
        dept.setName(name);
        dept.setDescription(req.description());
        if (req.headEmployeeId() != null) {
            Employee head = employeeRepository.findById(req.headEmployeeId())
                    .orElseThrow(() -> new ResourceNotFoundException("Department head employee not found."));
            dept.setDepartmentHead(head);
        }
        return toDeptResponse(departmentRepository.save(dept));
    }

    @Transactional
    public DepartmentResponse updateDepartment(Long id, DepartmentRequest req) {
        Department dept = departmentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Department not found."));
        String name = req.name().trim();
        if (departmentRepository.existsByNameIgnoreCaseAndIdNot(name, id)) {
            throw new ConflictException("Department name already exists.");
        }
        dept.setName(name);
        dept.setDescription(req.description());
        if (req.headEmployeeId() != null) {
            Employee head = employeeRepository.findById(req.headEmployeeId())
                    .orElseThrow(() -> new ResourceNotFoundException("Department head employee not found."));
            dept.setDepartmentHead(head);
        } else {
            dept.setDepartmentHead(null);
        }
        return toDeptResponse(departmentRepository.save(dept));
    }

    @Transactional
    public void deleteDepartment(Long id) {
        if (!departmentRepository.existsById(id)) {
            throw new ResourceNotFoundException("Department not found.");
        }
        if (employeeRepository.existsByDepartmentId(id)) {
            throw new ConflictException("Cannot delete department with assigned employees.");
        }
        departmentRepository.deleteById(id);
    }

    private DepartmentResponse toDeptResponse(Department d) {
        return new DepartmentResponse(
                d.getId(), d.getName(), d.getDescription(),
                d.getDepartmentHead() != null ? d.getDepartmentHead().getId() : null,
                d.getDepartmentHead() != null ? d.getDepartmentHead().getFullName() : null,
                d.getCreatedAt(), d.getUpdatedAt()
        );
    }

    // --- Designations ---
    @Transactional(readOnly = true)
    public List<DesignationResponse> getAllDesignations() {
        return designationRepository.findAll().stream()
                .map(d -> new DesignationResponse(d.getId(), d.getName(), d.getDescription(), d.getCreatedAt(), d.getUpdatedAt()))
                .toList();
    }

    @Transactional
    public DesignationResponse createDesignation(DesignationRequest req) {
        String name = req.name().trim();
        if (designationRepository.existsByNameIgnoreCase(name)) {
            throw new ConflictException("Designation name already exists.");
        }
        Designation des = new Designation();
        des.setName(name);
        des.setDescription(req.description());
        des = designationRepository.save(des);
        return new DesignationResponse(des.getId(), des.getName(), des.getDescription(), des.getCreatedAt(), des.getUpdatedAt());
    }

    @Transactional
    public DesignationResponse updateDesignation(Long id, DesignationRequest req) {
        Designation des = designationRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Designation not found."));
        String name = req.name().trim();
        if (designationRepository.existsByNameIgnoreCaseAndIdNot(name, id)) {
            throw new ConflictException("Designation name already exists.");
        }
        des.setName(name);
        des.setDescription(req.description());
        des = designationRepository.save(des);
        return new DesignationResponse(des.getId(), des.getName(), des.getDescription(), des.getCreatedAt(), des.getUpdatedAt());
    }

    @Transactional
    public void deleteDesignation(Long id) {
        if (!designationRepository.existsById(id)) {
            throw new ResourceNotFoundException("Designation not found.");
        }
        if (employeeRepository.existsByDesignationId(id)) {
            throw new ConflictException("Cannot delete designation assigned to employees.");
        }
        designationRepository.deleteById(id);
    }

    // --- Office Locations ---
    @Transactional(readOnly = true)
    public List<OfficeLocationResponse> getAllLocations() {
        return officeLocationRepository.findAll().stream()
                .map(l -> new OfficeLocationResponse(l.getId(), l.getLocationName(), l.getStreet(), l.getCity(), l.getRegionState(), l.getCreatedAt(), l.getUpdatedAt()))
                .toList();
    }

    @Transactional
    public OfficeLocationResponse createLocation(OfficeLocationRequest req) {
        String name = req.locationName().trim();
        if (officeLocationRepository.existsByLocationNameIgnoreCase(name)) {
            throw new ConflictException("Office location name already exists.");
        }
        OfficeLocation loc = new OfficeLocation();
        loc.setLocationName(name);
        loc.setStreet(req.street().trim());
        loc.setCity(req.city().trim());
        loc.setRegionState(req.regionState().trim());
        loc = officeLocationRepository.save(loc);
        return new OfficeLocationResponse(loc.getId(), loc.getLocationName(), loc.getStreet(), loc.getCity(), loc.getRegionState(), loc.getCreatedAt(), loc.getUpdatedAt());
    }

    @Transactional
    public OfficeLocationResponse updateLocation(Long id, OfficeLocationRequest req) {
        OfficeLocation loc = officeLocationRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Office location not found."));
        String name = req.locationName().trim();
        if (officeLocationRepository.existsByLocationNameIgnoreCaseAndIdNot(name, id)) {
            throw new ConflictException("Office location name already exists.");
        }
        loc.setLocationName(name);
        loc.setStreet(req.street().trim());
        loc.setCity(req.city().trim());
        loc.setRegionState(req.regionState().trim());
        loc = officeLocationRepository.save(loc);
        return new OfficeLocationResponse(loc.getId(), loc.getLocationName(), loc.getStreet(), loc.getCity(), loc.getRegionState(), loc.getCreatedAt(), loc.getUpdatedAt());
    }

    @Transactional
    public void deleteLocation(Long id) {
        if (!officeLocationRepository.existsById(id)) {
            throw new ResourceNotFoundException("Office location not found.");
        }
        if (employeeRepository.existsByOfficeLocationId(id)) {
            throw new ConflictException("Cannot delete office location assigned to employees.");
        }
        officeLocationRepository.deleteById(id);
    }

    // --- Shifts ---
    @Transactional(readOnly = true)
    public List<ShiftResponse> getAllShifts() {
        return shiftRepository.findAll().stream().map(this::toShiftResponse).toList();
    }

    @Transactional
    public ShiftResponse createShift(ShiftRequest req) {
        String name = req.shiftName().trim();
        if (name.isEmpty() || name.length() > 100) {
            throw new BadRequestException("Shift name must be between 1 and 100 characters.");
        }
        if (shiftRepository.existsByShiftNameIgnoreCase(name)) {
            throw new ConflictException("Shift name already exists.");
        }
        validateShiftTimes(req.startTime(), req.endTime(), req.graceMinutes());

        Shift shift = new Shift();
        shift.setShiftName(name);
        shift.setStartTime(req.startTime());
        shift.setEndTime(req.endTime());
        shift.setGraceMinutes(req.graceMinutes());
        return toShiftResponse(shiftRepository.save(shift));
    }

    @Transactional
    public ShiftResponse updateShift(Long id, ShiftRequest req) {
        Shift shift = shiftRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Shift not found."));
        String name = req.shiftName().trim();
        if (name.isEmpty() || name.length() > 100) {
            throw new BadRequestException("Shift name must be between 1 and 100 characters.");
        }
        if (shiftRepository.existsByShiftNameIgnoreCaseAndIdNot(name, id)) {
            throw new ConflictException("Shift name already exists.");
        }
        validateShiftTimes(req.startTime(), req.endTime(), req.graceMinutes());

        shift.setShiftName(name);
        shift.setStartTime(req.startTime());
        shift.setEndTime(req.endTime());
        shift.setGraceMinutes(req.graceMinutes());
        return toShiftResponse(shiftRepository.save(shift));
    }

    @Transactional
    public void deleteShift(Long id) {
        if (!shiftRepository.existsById(id)) {
            throw new ResourceNotFoundException("Shift not found.");
        }
        if (employeeRepository.existsByShiftId(id)) {
            throw new ConflictException("Cannot delete shift assigned to employees.");
        }
        shiftRepository.deleteById(id);
    }

    private void validateShiftTimes(LocalTime start, LocalTime end, Integer graceMinutes) {
        if (start.equals(end)) {
            throw new BadRequestException("End time must differ from start time.");
        }
        if (graceMinutes < 0 || graceMinutes > 30) {
            throw new BadRequestException("Grace minutes must be between 0 and 30.");
        }
        long duration = calculateShiftDurationMinutes(start, end);
        if (graceMinutes >= duration) {
            throw new BadRequestException("Grace minutes must be shorter than the shift duration.");
        }
    }

    public static long calculateShiftDurationMinutes(LocalTime start, LocalTime end) {
        if (end.isAfter(start)) {
            return Duration.between(start, end).toMinutes();
        }
        // Overnight shift
        return Duration.between(start, LocalTime.MAX).toMinutes() + 1 + Duration.between(LocalTime.MIN, end).toMinutes();
    }

    private ShiftResponse toShiftResponse(Shift s) {
        return new ShiftResponse(
                s.getId(), s.getShiftName(), s.getStartTime(), s.getEndTime(),
                s.getGraceMinutes(), calculateShiftDurationMinutes(s.getStartTime(), s.getEndTime()),
                s.getCreatedAt(), s.getUpdatedAt()
        );
    }
}
