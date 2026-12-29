package com.enterprise.hrm.config;

import com.enterprise.hrm.entity.*;
import com.enterprise.hrm.entity.enums.*;
import com.enterprise.hrm.repository.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.*;

@Component
public class DataSeeder implements CommandLineRunner {

    private final PermissionRepository permissionRepository;
    private final RoleRepository roleRepository;
    private final EmployeeRepository employeeRepository;
    private final UserAccountRepository userAccountRepository;
    private final DepartmentRepository departmentRepository;
    private final DesignationRepository designationRepository;
    private final OfficeLocationRepository officeLocationRepository;
    private final ShiftRepository shiftRepository;
    private final LeaveTypeRepository leaveTypeRepository;
    private final LeaveBalanceRepository leaveBalanceRepository;
    private final PasswordEncoder passwordEncoder;

    @Value("${app.bootstrap.super-admin-email}")
    private String superAdminEmail;

    @Value("${app.bootstrap.super-admin-password}")
    private String superAdminPassword;

    @Value("${app.bootstrap.super-admin-name}")
    private String superAdminName;

    public DataSeeder(
            PermissionRepository permissionRepository,
            RoleRepository roleRepository,
            EmployeeRepository employeeRepository,
            UserAccountRepository userAccountRepository,
            DepartmentRepository departmentRepository,
            DesignationRepository designationRepository,
            OfficeLocationRepository officeLocationRepository,
            ShiftRepository shiftRepository,
            LeaveTypeRepository leaveTypeRepository,
            LeaveBalanceRepository leaveBalanceRepository,
            PasswordEncoder passwordEncoder) {
        this.permissionRepository = permissionRepository;
        this.roleRepository = roleRepository;
        this.employeeRepository = employeeRepository;
        this.userAccountRepository = userAccountRepository;
        this.departmentRepository = departmentRepository;
        this.designationRepository = designationRepository;
        this.officeLocationRepository = officeLocationRepository;
        this.shiftRepository = shiftRepository;
        this.leaveTypeRepository = leaveTypeRepository;
        this.leaveBalanceRepository = leaveBalanceRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional
    public void run(String... args) {
        Map<String, Permission> perms = seedPermissions();
        Map<RoleName, Role> roles = seedRoles(perms);
        seedSuperAdmin(roles.get(RoleName.SUPER_ADMIN));
        seedOrganizationAndDemoData(roles);
    }

    private Map<String, Permission> seedPermissions() {
        List<String[]> defs = List.of(
                // Employee
                new String[]{"EMPLOYEE_VIEW", "View employee directory and details", "EMPLOYEE"},
                new String[]{"EMPLOYEE_CREATE", "Create and onboard employees", "EMPLOYEE"},
                new String[]{"EMPLOYEE_UPDATE", "Update employee records", "EMPLOYEE"},
                new String[]{"EMPLOYEE_STATUS_MANAGE", "Manage employee status", "EMPLOYEE"},
                new String[]{"PROFILE_VIEW_SELF", "View own employee profile", "PROFILE"},
                new String[]{"PROFILE_UPDATE_SELF", "Update own phone number", "PROFILE"},
                // Organization
                new String[]{"DEPARTMENT_VIEW", "View departments", "ORGANIZATION"},
                new String[]{"DEPARTMENT_MANAGE", "Create, edit, delete departments", "ORGANIZATION"},
                new String[]{"DESIGNATION_VIEW", "View designations", "ORGANIZATION"},
                new String[]{"DESIGNATION_MANAGE", "Create, edit, delete designations", "ORGANIZATION"},
                new String[]{"LOCATION_VIEW", "View office locations", "ORGANIZATION"},
                new String[]{"LOCATION_CREATE", "Create office locations", "ORGANIZATION"},
                new String[]{"LOCATION_UPDATE", "Update office locations", "ORGANIZATION"},
                new String[]{"LOCATION_DELETE", "Delete office locations", "ORGANIZATION"},
                // Access / RBAC
                new String[]{"ROLE_VIEW", "View roles and permissions", "ACCESS"},
                new String[]{"ROLE_MANAGE", "Manage role permissions", "ACCESS"},
                new String[]{"USER_VIEW", "View user accounts", "ACCESS"},
                new String[]{"USER_MANAGE", "Manage user account status and roles", "ACCESS"},
                // Shift
                new String[]{"SHIFT_VIEW", "View shifts", "SHIFT"},
                new String[]{"SHIFT_MANAGE", "Create, edit, delete shifts", "SHIFT"},
                // Attendance
                new String[]{"ATTENDANCE_SELF", "Check-in, check-out, view own attendance", "ATTENDANCE"},
                new String[]{"ATTENDANCE_TEAM_VIEW", "View reporting team attendance", "ATTENDANCE"},
                new String[]{"ATTENDANCE_ADMIN", "Manage all employee attendance", "ATTENDANCE"},
                // Leave
                new String[]{"LEAVE_SELF", "Apply, view, cancel own leave", "LEAVE"},
                new String[]{"LEAVE_TEAM_REVIEW", "Approve or reject team leave requests", "LEAVE"},
                new String[]{"LEAVE_ADMIN", "Manage leave types, balances, and all requests", "LEAVE"},
                // Timesheet
                new String[]{"TIMESHEET_SELF", "Create, submit, view own timesheets", "TIMESHEET"},
                new String[]{"TIMESHEET_TEAM_REVIEW", "Approve or reject team timesheets", "TIMESHEET"},
                new String[]{"TIMESHEET_ADMIN", "Manage all timesheets", "TIMESHEET"},
                // Payroll
                new String[]{"PAYROLL_SELF", "View own payroll", "PAYROLL"},
                new String[]{"PAYROLL_VIEW", "View all payroll records", "PAYROLL"},
                new String[]{"PAYROLL_MANAGE", "Generate and process payroll", "PAYROLL"},
                new String[]{"PAYROLL_PAY", "Mark payroll as paid", "PAYROLL"},
                // Dashboard
                new String[]{"DASHBOARD_SELF", "View personal dashboard", "DASHBOARD"},
                new String[]{"DASHBOARD_TEAM", "View team dashboard", "DASHBOARD"},
                new String[]{"DASHBOARD_ADMIN", "View organization-wide dashboard", "DASHBOARD"}
        );

        Map<String, Permission> map = new HashMap<>();
        for (String[] def : defs) {
            Permission p = permissionRepository.findByName(def[0])
                    .orElseGet(() -> permissionRepository.save(new Permission(def[0], def[1], def[2])));
            map.put(def[0], p);
        }
        return map;
    }

    private Map<RoleName, Role> seedRoles(Map<String, Permission> perms) {
        Map<RoleName, Role> map = new EnumMap<>(RoleName.class);

        Role superAdmin = roleRepository.findByName(RoleName.SUPER_ADMIN)
                .orElseGet(() -> new Role(RoleName.SUPER_ADMIN, "System Super Administrator"));
        superAdmin.setPermissions(new HashSet<>(perms.values()));
        map.put(RoleName.SUPER_ADMIN, roleRepository.save(superAdmin));

        Role admin = roleRepository.findByName(RoleName.ADMIN)
                .orElseGet(() -> new Role(RoleName.ADMIN, "Organization Administrator"));
        admin.setPermissions(selectPerms(perms,
                "EMPLOYEE_VIEW", "EMPLOYEE_CREATE", "EMPLOYEE_UPDATE", "EMPLOYEE_STATUS_MANAGE",
                "PROFILE_VIEW_SELF", "PROFILE_UPDATE_SELF",
                "DEPARTMENT_VIEW", "DEPARTMENT_MANAGE", "DESIGNATION_VIEW", "DESIGNATION_MANAGE",
                "LOCATION_VIEW", "LOCATION_CREATE", "LOCATION_UPDATE", "LOCATION_DELETE",
                "ROLE_VIEW", "USER_VIEW", "USER_MANAGE", "SHIFT_VIEW", "SHIFT_MANAGE",
                "ATTENDANCE_SELF", "ATTENDANCE_ADMIN", "LEAVE_SELF", "LEAVE_ADMIN",
                "TIMESHEET_SELF", "TIMESHEET_ADMIN", "PAYROLL_SELF", "PAYROLL_VIEW",
                "DASHBOARD_SELF", "DASHBOARD_ADMIN"));
        map.put(RoleName.ADMIN, roleRepository.save(admin));

        Role hr = roleRepository.findByName(RoleName.HR)
                .orElseGet(() -> new Role(RoleName.HR, "Human Resources"));
        hr.setPermissions(selectPerms(perms,
                "EMPLOYEE_VIEW", "EMPLOYEE_CREATE", "EMPLOYEE_UPDATE", "EMPLOYEE_STATUS_MANAGE",
                "PROFILE_VIEW_SELF", "PROFILE_UPDATE_SELF",
                "DEPARTMENT_VIEW", "DEPARTMENT_MANAGE", "DESIGNATION_VIEW", "DESIGNATION_MANAGE",
                "LOCATION_VIEW", "SHIFT_VIEW", "SHIFT_MANAGE",
                "ATTENDANCE_SELF", "ATTENDANCE_ADMIN", "LEAVE_SELF", "LEAVE_ADMIN",
                "TIMESHEET_SELF", "TIMESHEET_ADMIN", "PAYROLL_SELF", "PAYROLL_VIEW", "PAYROLL_MANAGE", "PAYROLL_PAY",
                "DASHBOARD_SELF", "DASHBOARD_ADMIN"));
        map.put(RoleName.HR, roleRepository.save(hr));

        Role manager = roleRepository.findByName(RoleName.MANAGER)
                .orElseGet(() -> new Role(RoleName.MANAGER, "Reporting Manager"));
        manager.setPermissions(selectPerms(perms,
                "EMPLOYEE_VIEW", "PROFILE_VIEW_SELF", "PROFILE_UPDATE_SELF",
                "DEPARTMENT_VIEW", "DESIGNATION_VIEW", "LOCATION_VIEW", "SHIFT_VIEW",
                "ATTENDANCE_SELF", "ATTENDANCE_TEAM_VIEW",
                "LEAVE_SELF", "LEAVE_TEAM_REVIEW",
                "TIMESHEET_SELF", "TIMESHEET_TEAM_REVIEW",
                "PAYROLL_SELF", "DASHBOARD_SELF", "DASHBOARD_TEAM"));
        map.put(RoleName.MANAGER, roleRepository.save(manager));

        Role employee = roleRepository.findByName(RoleName.EMPLOYEE)
                .orElseGet(() -> new Role(RoleName.EMPLOYEE, "Standard Employee"));
        employee.setPermissions(selectPerms(perms,
                "PROFILE_VIEW_SELF", "PROFILE_UPDATE_SELF",
                "ATTENDANCE_SELF", "LEAVE_SELF", "TIMESHEET_SELF", "PAYROLL_SELF", "DASHBOARD_SELF"));
        map.put(RoleName.EMPLOYEE, roleRepository.save(employee));

        return map;
    }

    private Set<Permission> selectPerms(Map<String, Permission> all, String... names) {
        Set<Permission> set = new HashSet<>();
        for (String name : names) {
            Permission p = all.get(name);
            if (p != null) set.add(p);
        }
        return set;
    }

    private void seedSuperAdmin(Role superAdminRole) {
        if (userAccountRepository.existsByEmailIgnoreCase(superAdminEmail)) {
            return;
        }
        Employee emp = employeeRepository.findByEmailIgnoreCase(superAdminEmail).orElseGet(() -> {
            Employee e = new Employee();
            e.setEmployeeCode("EMP-0001");
            e.setFullName(superAdminName);
            e.setEmail(superAdminEmail);
            e.setPhone("+91-9000000001");
            e.setJoiningDate(LocalDate.of(2024, 1, 1));
            e.setEmploymentType(EmploymentType.FULL_TIME);
            e.setEmploymentStatus(EmploymentStatus.ACTIVE);
            e.setBasicSalary(new BigDecimal("150000.00"));
            return employeeRepository.save(e);
        });

        UserAccount user = new UserAccount();
        user.setEmployee(emp);
        user.setEmail(superAdminEmail);
        user.setPasswordHash(passwordEncoder.encode(superAdminPassword));
        user.setStatus(UserStatus.ACTIVE);
        user.setRoles(Set.of(superAdminRole));
        userAccountRepository.save(user);
    }

    private void seedOrganizationAndDemoData(Map<RoleName, Role> roles) {
        if (officeLocationRepository.count() == 0) {
            OfficeLocation blr = new OfficeLocation();
            blr.setLocationName("Bengaluru Office");
            blr.setStreet("MG Road");
            blr.setCity("Bengaluru");
            blr.setRegionState("Karnataka");
            officeLocationRepository.save(blr);

            OfficeLocation hyd = new OfficeLocation();
            hyd.setLocationName("Hyderabad Office");
            hyd.setStreet("HITEC City");
            hyd.setCity("Hyderabad");
            hyd.setRegionState("Telangana");
            officeLocationRepository.save(hyd);

            OfficeLocation pun = new OfficeLocation();
            pun.setLocationName("Pune Office");
            pun.setStreet("Hinjewadi");
            pun.setCity("Pune");
            pun.setRegionState("Maharashtra");
            officeLocationRepository.save(pun);
        }

        if (departmentRepository.count() == 0) {
            for (String[] d : List.of(
                    new String[]{"Engineering", "Software Development and Architecture"},
                    new String[]{"Human Resources", "People Operations and Talent"},
                    new String[]{"Finance", "Payroll, Accounting and Compliance"}
            )) {
                Department dept = new Department();
                dept.setName(d[0]);
                dept.setDescription(d[1]);
                departmentRepository.save(dept);
            }
        }

        if (designationRepository.count() == 0) {
            for (String[] d : List.of(
                    new String[]{"Software Engineer", "Full-stack / Backend Developer"},
                    new String[]{"Engineering Manager", "Leads engineering teams"},
                    new String[]{"HR Manager", "Manages HR operations"}
            )) {
                Designation des = new Designation();
                des.setName(d[0]);
                des.setDescription(d[1]);
                designationRepository.save(des);
            }
        }

        if (shiftRepository.count() == 0) {
            Shift day = new Shift();
            day.setShiftName("General Day Shift");
            day.setStartTime(LocalTime.of(9, 30));
            day.setEndTime(LocalTime.of(18, 30));
            day.setGraceMinutes(15);
            shiftRepository.save(day);

            Shift night = new Shift();
            night.setShiftName("Night Support Shift");
            night.setStartTime(LocalTime.of(22, 0));
            night.setEndTime(LocalTime.of(6, 0));
            night.setGraceMinutes(15);
            shiftRepository.save(night);
        }

        if (leaveTypeRepository.count() == 0) {
            LeaveType cl = new LeaveType();
            cl.setName("Casual Leave");
            cl.setDescription("Short-term personal leave");
            cl.setDefaultDaysPerYear(12);
            cl.setPaid(true);
            leaveTypeRepository.save(cl);

            LeaveType sl = new LeaveType();
            sl.setName("Sick Leave");
            sl.setDescription("Medical and health leave");
            sl.setDefaultDaysPerYear(10);
            sl.setPaid(true);
            leaveTypeRepository.save(sl);

            LeaveType el = new LeaveType();
            el.setName("Earned Leave");
            el.setDescription("Annual privileged leave");
            el.setDefaultDaysPerYear(15);
            el.setPaid(true);
            leaveTypeRepository.save(el);
        }

        // Seed demo HR, Manager, and Employee if not present
        if (!userAccountRepository.existsByEmailIgnoreCase("hr@hrms.com")) {
            Department hrDept = departmentRepository.findByNameContainingIgnoreCase("Human").stream().findFirst().orElse(null);
            Department engDept = departmentRepository.findByNameContainingIgnoreCase("Engineering").stream().findFirst().orElse(null);
            Shift dayShift = shiftRepository.findAll().stream().findFirst().orElse(null);
            OfficeLocation blr = officeLocationRepository.findAll().stream().findFirst().orElse(null);

            Employee hrEmp = createDemoEmployee("EMP-0002", "Priya Sharma", "hr@hrms.com", "+91-9876543210",
                    hrDept, null, blr, null, dayShift, new BigDecimal("85000.00"), roles.get(RoleName.HR), "Hr@12345");

            Employee mgrEmp = createDemoEmployee("EMP-0003", "Rohan Verma", "manager@hrms.com", "+91-9876543211",
                    engDept, null, blr, hrEmp, dayShift, new BigDecimal("110000.00"), roles.get(RoleName.MANAGER), "Manager@123");

            createDemoEmployee("EMP-0004", "Ananya Iyer", "employee@hrms.com", "+91-9876543212",
                    engDept, null, blr, mgrEmp, dayShift, new BigDecimal("70000.00"), roles.get(RoleName.EMPLOYEE), "Employee@123");
        }
    }

    private Employee createDemoEmployee(
            String code, String name, String email, String phone,
            Department dept, Designation des, OfficeLocation loc, Employee manager, Shift shift,
            BigDecimal salary, Role role, String rawPassword) {
        Employee emp = new Employee();
        emp.setEmployeeCode(code);
        emp.setFullName(name);
        emp.setEmail(email);
        emp.setPhone(phone);
        emp.setDepartment(dept);
        emp.setDesignation(des);
        emp.setOfficeLocation(loc);
        emp.setManager(manager);
        emp.setShift(shift);
        emp.setJoiningDate(LocalDate.of(2025, 1, 15));
        emp.setEmploymentType(EmploymentType.FULL_TIME);
        emp.setEmploymentStatus(EmploymentStatus.ACTIVE);
        emp.setBasicSalary(salary);
        emp = employeeRepository.save(emp);

        UserAccount user = new UserAccount();
        user.setEmployee(emp);
        user.setEmail(email);
        user.setPasswordHash(passwordEncoder.encode(rawPassword));
        user.setStatus(UserStatus.ACTIVE);
        user.setRoles(Set.of(role));
        userAccountRepository.save(user);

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
        return emp;
    }
}
