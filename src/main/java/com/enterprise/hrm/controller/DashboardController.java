package com.enterprise.hrm.controller;

import com.enterprise.hrm.entity.Employee;
import com.enterprise.hrm.entity.Payroll;
import com.enterprise.hrm.entity.enums.*;
import com.enterprise.hrm.repository.*;
import com.enterprise.hrm.security.HrmUserDetails;
import com.enterprise.hrm.security.SecurityUtils;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.ZoneId;
import java.util.*;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/dashboard")
public class DashboardController {

    private static final ZoneId IST = ZoneId.of("Asia/Kolkata");

    private final EmployeeRepository employeeRepository;
    private final AttendanceRepository attendanceRepository;
    private final LeaveRequestRepository leaveRequestRepository;
    private final TimesheetRepository timesheetRepository;
    private final PayrollRepository payrollRepository;

    public DashboardController(
            EmployeeRepository employeeRepository,
            AttendanceRepository attendanceRepository,
            LeaveRequestRepository leaveRequestRepository,
            TimesheetRepository timesheetRepository,
            PayrollRepository payrollRepository) {
        this.employeeRepository = employeeRepository;
        this.attendanceRepository = attendanceRepository;
        this.leaveRequestRepository = leaveRequestRepository;
        this.timesheetRepository = timesheetRepository;
        this.payrollRepository = payrollRepository;
    }

    @GetMapping("/summary")
    @PreAuthorize("hasAuthority('DASHBOARD_SELF') or hasAuthority('DASHBOARD_TEAM') or hasAuthority('DASHBOARD_ADMIN')")
    public ResponseEntity<Map<String, Object>> getSummary() {
        HrmUserDetails current = SecurityUtils.getCurrentUser();
        Map<String, Object> result = new LinkedHashMap<>();
        LocalDate today = LocalDate.now(IST);
        String currentMonth = YearMonth.now(IST).toString();

        if (current.hasPermission("DASHBOARD_ADMIN")) {
            List<Employee> allEmployees = employeeRepository.findAll();
            Map<String, Object> workforce = new LinkedHashMap<>();
            workforce.put("totalEmployees", allEmployees.size());
            workforce.put("activeEmployees", employeeRepository.countByEmploymentStatus(EmploymentStatus.ACTIVE));
            workforce.put("inactiveEmployees", employeeRepository.countByEmploymentStatus(EmploymentStatus.INACTIVE));
            workforce.put("invitedEmployees", employeeRepository.countByEmploymentStatus(EmploymentStatus.INVITED));

            Map<String, Long> byDepartment = allEmployees.stream()
                    .collect(Collectors.groupingBy(
                            e -> e.getDepartment() != null ? e.getDepartment().getName() : "Unassigned",
                            Collectors.counting()));
            workforce.put("byDepartment", byDepartment);

            Map<String, Long> byLocation = allEmployees.stream()
                    .collect(Collectors.groupingBy(
                            e -> e.getOfficeLocation() != null ? e.getOfficeLocation().getLocationName() : "Unassigned",
                            Collectors.counting()));
            workforce.put("byLocation", byLocation);

            Map<String, Long> byType = allEmployees.stream()
                    .collect(Collectors.groupingBy(e -> e.getEmploymentType().name(), Collectors.counting()));
            workforce.put("byEmploymentType", byType);
            result.put("workforce", workforce);

            Map<String, Object> attendance = new LinkedHashMap<>();
            attendance.put("date", today.toString());
            attendance.put("present", attendanceRepository.countByAttendanceDateAndStatus(today, AttendanceStatus.PRESENT));
            attendance.put("late", attendanceRepository.countByAttendanceDateAndStatus(today, AttendanceStatus.LATE));
            attendance.put("halfDay", attendanceRepository.countByAttendanceDateAndStatus(today, AttendanceStatus.HALF_DAY));
            attendance.put("onLeave", attendanceRepository.countByAttendanceDateAndStatus(today, AttendanceStatus.ON_LEAVE));
            result.put("attendance", attendance);

            List<Payroll> monthPayrolls = payrollRepository.findByPayrollMonth(currentMonth);
            BigDecimal totalNet = monthPayrolls.stream().map(Payroll::getNetSalary).reduce(BigDecimal.ZERO, BigDecimal::add);
            Map<String, Object> payroll = new LinkedHashMap<>();
            payroll.put("month", currentMonth);
            payroll.put("totalAmount", totalNet);
            payroll.put("draftCount", monthPayrolls.stream().filter(p -> p.getPaymentStatus() == PayrollStatus.DRAFT).count());
            payroll.put("processedCount", monthPayrolls.stream().filter(p -> p.getPaymentStatus() == PayrollStatus.PROCESSED).count());
            payroll.put("paidCount", monthPayrolls.stream().filter(p -> p.getPaymentStatus() == PayrollStatus.PAID).count());
            result.put("payroll", payroll);

            result.put("pendingLeaves", leaveRequestRepository.countByStatus(LeaveStatus.PENDING));
            result.put("submittedTimesheets", timesheetRepository.countByStatus(TimesheetStatus.SUBMITTED));
        } else if (current.hasPermission("DASHBOARD_TEAM")) {
            List<Employee> team = employeeRepository.findByManagerId(current.getEmployeeId());
            result.put("teamSize", team.size());
        }

        // Personal summary for all authenticated users
        Map<String, Object> self = new LinkedHashMap<>();
        self.put("todayCheckedIn", attendanceRepository.findByEmployeeIdAndAttendanceDate(current.getEmployeeId(), today).isPresent());
        result.put("self", self);

        return ResponseEntity.ok(result);
    }
}
