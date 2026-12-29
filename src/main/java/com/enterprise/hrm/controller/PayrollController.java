package com.enterprise.hrm.controller;

import com.enterprise.hrm.dto.PayrollDtos.*;
import com.enterprise.hrm.service.PayrollService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/payroll")
public class PayrollController {

    private final PayrollService payrollService;

    public PayrollController(PayrollService payrollService) {
        this.payrollService = payrollService;
    }

    @PostMapping("/generate")
    @PreAuthorize("hasAuthority('PAYROLL_MANAGE')")
    public ResponseEntity<PayrollResponse> generate(@Valid @RequestBody GeneratePayrollRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(payrollService.generateOrUpdateDraft(request));
    }

    @PostMapping("/{id}/process")
    @PreAuthorize("hasAuthority('PAYROLL_MANAGE')")
    public ResponseEntity<PayrollResponse> process(@PathVariable Long id) {
        return ResponseEntity.ok(payrollService.processPayroll(id));
    }

    @PostMapping("/{id}/pay")
    @PreAuthorize("hasAuthority('PAYROLL_PAY')")
    public ResponseEntity<PayrollResponse> markPaid(@PathVariable Long id) {
        return ResponseEntity.ok(payrollService.markAsPaid(id));
    }

    @GetMapping("/me")
    @PreAuthorize("hasAuthority('PAYROLL_SELF')")
    public ResponseEntity<Page<PayrollResponse>> myPayroll(@PageableDefault(size = 20) Pageable pageable) {
        return ResponseEntity.ok(payrollService.getMyPayroll(pageable));
    }

    @GetMapping
    @PreAuthorize("hasAuthority('PAYROLL_VIEW')")
    public ResponseEntity<Page<PayrollResponse>> allPayroll(
            @RequestParam(required = false) String month,
            @PageableDefault(size = 20) Pageable pageable) {
        return ResponseEntity.ok(payrollService.getAllPayroll(month, pageable));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('PAYROLL_SELF') or hasAuthority('PAYROLL_VIEW')")
    public ResponseEntity<PayrollResponse> getById(@PathVariable Long id) {
        return ResponseEntity.ok(payrollService.getPayrollById(id));
    }
}
