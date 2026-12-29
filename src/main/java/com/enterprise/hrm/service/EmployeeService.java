package com.enterprise.hrm.service;

import com.enterprise.hrm.dto.EmployeeDtos.*;
import com.enterprise.hrm.entity.*;
import com.enterprise.hrm.entity.enums.EmploymentStatus;
import com.enterprise.hrm.entity.enums.UserStatus;
import com.enterprise.hrm.exception.*;
import com.enterprise.hrm.repository.*;
import com.enterprise.hrm.security.HrmUserDetails;
import com.enterprise.hrm.security.SecurityUtils;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;

@Service
public class EmployeeService {

    private final EmployeeRepository employeeRepository;
    private final DepartmentRepository departmentRepository;
    private final DesignationRepository designationRepository;
    private final OfficeLocationRepository officeLocationRepository;
    private final ShiftRepository shiftRepository;
    private final UserAccountRepository userAccountRepository;
    private final LeaveTypeRepository leaveTypeRepository;
    private final LeaveBalanceRepository leaveBalanceRepository;
    private final AuthService authService;

    public EmployeeService(
            EmployeeRepository employeeRepository,
            DepartmentRepository departmentRepository,
            DesignationRepository designationRepository,
            OfficeLocationRepository officeLocationRepository,
            ShiftRepository shiftRepository,
            UserAccountRepository userAccountRepository,
            LeaveTypeRepository leaveTypeRepository,
            LeaveBalanceRepository leaveBalanceRepository,
            AuthService authService) {
        this.employeeRepository = employeeRepository;
        this.departmentRepository = departmentRepository;
        this.designationRepository = designationRepository;
        this.officeLocationRepository = officeLocationRepository;
        this.shiftRepository = shiftRepository;
        this.userAccountRepository = userAccountRepository;
        this.leaveTypeRepository = leaveTypeRepository;
        this.leaveBalanceRepository = leaveBalanceRepository;
        this.authService = authService;
    }

    @Transactional
    public EmployeeResponse createEmployee(CreateEmployeeRequest req) {
        String code = req.employeeCode().trim();
        String email = req.email().trim().toLowerCase();

        if (employeeRepository.existsByEmployeeCodeIgnoreCase(code)) {
            throw new ConflictException("Employee ID already exists: " + code);
        }
        if (employeeRepository.existsByEmailIgnoreCase(email)) {
            throw new ConflictException("Employee email already exists: " + email);
        }

        Employee emp = new Employee();
        emp.setEmployeeCode(code);
        emp.setFullName(req.fullName().trim());
        emp.setEmail(email);
        emp.setPhone(req.phone().trim());
        emp.setJoiningDate(req.joiningDate());
        emp.setEmploymentType(req.employmentType());
        emp.setEmploymentStatus(EmploymentStatus.INVITED);
        emp.setBasicSalary(req.basicSalary() != null ? req.basicSalary() : BigDecimal.ZERO);

        applyOrgFields(emp, req.departmentId(), req.designationId(), req.officeLocationId(), req.managerId(), req.shiftId());

        emp = employeeRepository.save(emp);

        // Initialize leave balances for the current year
        int year = LocalDate.now().getYear();
        for (LeaveType lt : leaveTypeRepository.findAll()) {
            LeaveBalance bal = new LeaveBalance();
            bal.setEmployee(emp);
            bal.setLeaveType(lt);
            bal.setLeaveYear(year);
            bal.setTotalDays(lt.getDefaultDaysPerYear());
            bal.setUsedDays(0);
            leaveBalanceRepository.save(bal);
        }

        String rawToken = authService.createInvitationTokenForEmployee(emp);
        return toResponse(emp, rawToken);
    }

    @Transactional(readOnly = true)
    public Page<EmployeeResponse> searchEmployees(
            String search, Long departmentId, Long designationId, Long locationId,
            EmploymentStatus status, Pageable pageable) {
        HrmUserDetails current = SecurityUtils.getCurrentUser();
        boolean isOrgWide = current.hasRole("SUPER_ADMIN") || current.hasRole("ADMIN") || current.hasRole("HR");
        if (!isOrgWide && !current.hasRole("MANAGER")) {
            throw new ForbiddenException("You do not have permission to view the employee directory.");
        }
        Page<Employee> page = employeeRepository.searchEmployees(
                (search != null && !search.isBlank()) ? search.trim() : null,
                departmentId, designationId, locationId, status, pageable);
        return page.map(e -> toResponse(e, null));
    }

    @Transactional(readOnly = true)
    public EmployeeResponse getEmployeeById(Long id) {
        Employee emp = employeeRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Employee not found."));
        enforceRecordAccess(emp);
        return toResponse(emp, null);
    }

    @Transactional(readOnly = true)
    public EmployeeResponse getMyProfile() {
        Long empId = SecurityUtils.getCurrentEmployeeId();
        Employee emp = employeeRepository.findById(empId)
                .orElseThrow(() -> new ResourceNotFoundException("Employee profile not found."));
        return toResponse(emp, null);
    }

    @Transactional
    public EmployeeResponse updateMyPhone(UpdatePhoneRequest req) {
        Long empId = SecurityUtils.getCurrentEmployeeId();
        Employee emp = employeeRepository.findById(empId)
                .orElseThrow(() -> new ResourceNotFoundException("Employee profile not found."));
        emp.setPhone(req.phone().trim());
        return toResponse(employeeRepository.save(emp), null);
    }

    @Transactional
    public EmployeeResponse updateEmployee(Long id, UpdateEmployeeRequest req) {
        Employee emp = employeeRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Employee not found."));

        emp.setFullName(req.fullName().trim());
        emp.setPhone(req.phone().trim());
        emp.setJoiningDate(req.joiningDate());
        emp.setEmploymentType(req.employmentType());
        if (req.basicSalary() != null) {
            emp.setBasicSalary(req.basicSalary());
        }
        applyOrgFields(emp, req.departmentId(), req.designationId(), req.officeLocationId(), req.managerId(), req.shiftId());

        return toResponse(employeeRepository.save(emp), null);
    }

    @Transactional
    public EmployeeResponse updateEmployeeStatus(Long id, UpdateEmployeeStatusRequest req) {
        Employee emp = employeeRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Employee not found."));
        emp.setEmploymentStatus(req.status());
        emp = employeeRepository.save(emp);

        userAccountRepository.findByEmployeeId(id).ifPresent(user -> {
            if (req.status() == EmploymentStatus.INACTIVE || req.status() == EmploymentStatus.TERMINATED) {
                user.setStatus(UserStatus.INACTIVE);
                user.setTokenVersion(user.getTokenVersion() + 1); // Invalidate all active sessions
                userAccountRepository.save(user);
            } else if (req.status() == EmploymentStatus.ACTIVE && user.getPasswordHash() != null) {
                user.setStatus(UserStatus.ACTIVE);
                userAccountRepository.save(user);
            }
        });

        return toResponse(emp, null);
    }

    private void applyOrgFields(
            Employee emp, Long deptId, Long desigId, Long locId, Long managerId, Long shiftId) {
        if (deptId != null) {
            emp.setDepartment(departmentRepository.findById(deptId)
                    .orElseThrow(() -> new BadRequestException("Invalid department selected.")));
        } else {
            emp.setDepartment(null);
        }
        if (desigId != null) {
            emp.setDesignation(designationRepository.findById(desigId)
                    .orElseThrow(() -> new BadRequestException("Invalid designation selected.")));
        } else {
            emp.setDesignation(null);
        }
        if (locId != null) {
            emp.setOfficeLocation(officeLocationRepository.findById(locId)
                    .orElseThrow(() -> new BadRequestException("Invalid office location selected.")));
        } else {
            emp.setOfficeLocation(null);
        }
        if (shiftId != null) {
            emp.setShift(shiftRepository.findById(shiftId)
                    .orElseThrow(() -> new BadRequestException("Invalid shift selected.")));
        } else {
            emp.setShift(null);
        }
        if (managerId != null) {
            if (emp.getId() != null && emp.getId().equals(managerId)) {
                throw new BadRequestException("An employee cannot be their own manager.");
            }
            Employee mgr = employeeRepository.findById(managerId)
                    .orElseThrow(() -> new BadRequestException("Invalid manager selected."));
            if (mgr.getEmploymentStatus() != EmploymentStatus.ACTIVE) {
                throw new BadRequestException("Selected manager is not active.");
            }
            emp.setManager(mgr);
        } else {
            emp.setManager(null);
        }
    }

    private void enforceRecordAccess(Employee target) {
        HrmUserDetails current = SecurityUtils.getCurrentUser();
        if (current.hasRole("SUPER_ADMIN") || current.hasRole("ADMIN") || current.hasRole("HR")) {
            return;
        }
        if (target.getId().equals(current.getEmployeeId())) {
            return;
        }
        if (current.hasRole("MANAGER") && target.getManager() != null
                && target.getManager().getId().equals(current.getEmployeeId())) {
            return;
        }
        throw new ForbiddenException("You are not authorized to access this employee's record.");
    }

    private EmployeeResponse toResponse(Employee e, String invitationToken) {
        return new EmployeeResponse(
                e.getId(),
                e.getEmployeeCode(),
                e.getFullName(),
                e.getEmail(),
                e.getPhone(),
                e.getDepartment() != null ? e.getDepartment().getId() : null,
                e.getDepartment() != null ? e.getDepartment().getName() : null,
                e.getDesignation() != null ? e.getDesignation().getId() : null,
                e.getDesignation() != null ? e.getDesignation().getName() : null,
                e.getOfficeLocation() != null ? e.getOfficeLocation().getId() : null,
                e.getOfficeLocation() != null ? e.getOfficeLocation().getLocationName() : null,
                e.getManager() != null ? e.getManager().getId() : null,
                e.getManager() != null ? e.getManager().getFullName() : null,
                e.getShift() != null ? e.getShift().getId() : null,
                e.getShift() != null ? e.getShift().getShiftName() : null,
                e.getJoiningDate(),
                e.getEmploymentType(),
                e.getEmploymentStatus(),
                e.getBasicSalary(),
                e.getCreatedAt(),
                e.getUpdatedAt(),
                invitationToken
        );
    }
}
