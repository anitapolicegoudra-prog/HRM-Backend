package com.enterprise.hrm;

import com.enterprise.hrm.entity.InvitationToken;
import com.enterprise.hrm.repository.InvitationTokenRepository;
import com.enterprise.hrm.security.TokenHashUtil;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class HrmsIntegrationTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private InvitationTokenRepository invitationTokenRepository;

    private String loginAndGetToken(String email, String password) throws Exception {
        MvcResult res = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + email + "\",\"password\":\"" + password + "\"}"))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode json = objectMapper.readTree(res.getResponse().getContentAsString());
        return json.get("token").asText();
    }

    @Test
    void loginSuccessAndFailure() throws Exception {
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"superadmin@hrms.com\",\"password\":\"SuperAdmin@123\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("superadmin@hrms.com"))
                .andExpect(jsonPath("$.token").isNotEmpty());

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"superadmin@hrms.com\",\"password\":\"WrongPass\"}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void logoutRevokesToken() throws Exception {
        String token = loginAndGetToken("employee@hrms.com", "Employee@123");

        mockMvc.perform(get("/api/auth/me").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/auth/logout").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/auth/me").header("Authorization", "Bearer " + token))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void employeeOnboardingActivationAndDuplicateCheck() throws Exception {
        String hrToken = loginAndGetToken("hr@hrms.com", "Hr@12345");

        String createBody = """
                {
                  "employeeCode": "EMP-9001",
                  "fullName": "Test Onboard",
                  "email": "test.onboard@hrms.com",
                  "phone": "+91-9999999999",
                  "joiningDate": "2026-01-01",
                  "employmentType": "FULL_TIME",
                  "basicSalary": 60000
                }
                """;

        MvcResult createRes = mockMvc.perform(post("/api/employees")
                        .header("Authorization", "Bearer " + hrToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createBody))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.employmentStatus").value("INVITED"))
                .andReturn();

        String invToken = objectMapper.readTree(createRes.getResponse().getContentAsString())
                .get("invitationToken").asText();

        // Duplicate employeeCode rejected
        mockMvc.perform(post("/api/employees")
                        .header("Authorization", "Bearer " + hrToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createBody))
                .andExpect(status().isConflict());

        // Password mismatch rejected
        mockMvc.perform(post("/api/auth/activate")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"token\":\"" + invToken + "\",\"password\":\"Pass@1234\",\"confirmPassword\":\"Mismatch@1\"}"))
                .andExpect(status().isBadRequest());

        // Valid activation
        mockMvc.perform(post("/api/auth/activate")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"token\":\"" + invToken + "\",\"password\":\"Pass@1234\",\"confirmPassword\":\"Pass@1234\"}"))
                .andExpect(status().isOk());

        // Reused token rejected
        mockMvc.perform(post("/api/auth/activate")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"token\":\"" + invToken + "\",\"password\":\"Pass@1234\",\"confirmPassword\":\"Pass@1234\"}"))
                .andExpect(status().isBadRequest());

        // Newly activated employee can log in
        loginAndGetToken("test.onboard@hrms.com", "Pass@1234");
    }

    @Test
    void expiredInvitationRejected() throws Exception {
        String hrToken = loginAndGetToken("hr@hrms.com", "Hr@12345");
        MvcResult res = mockMvc.perform(post("/api/employees")
                        .header("Authorization", "Bearer " + hrToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "employeeCode": "EMP-9002",
                                  "fullName": "Expired User",
                                  "email": "expired@hrms.com",
                                  "phone": "9999999998",
                                  "joiningDate": "2026-01-01",
                                  "employmentType": "FULL_TIME"
                                }
                                """))
                .andExpect(status().isCreated())
                .andReturn();

        String rawToken = objectMapper.readTree(res.getResponse().getContentAsString()).get("invitationToken").asText();
        InvitationToken entity = invitationTokenRepository.findByTokenHash(TokenHashUtil.sha256(rawToken)).orElseThrow();
        entity.setExpiresAt(Instant.now().minus(1, ChronoUnit.HOURS));
        invitationTokenRepository.save(entity);

        mockMvc.perform(post("/api/auth/activate")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"token\":\"" + rawToken + "\",\"password\":\"Pass@1234\",\"confirmPassword\":\"Pass@1234\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void rbacAndSuperAdminProtection() throws Exception {
        String empToken = loginAndGetToken("employee@hrms.com", "Employee@123");
        String adminToken = loginAndGetToken("superadmin@hrms.com", "SuperAdmin@123");

        // Employee cannot access another employee's record
        mockMvc.perform(get("/api/employees/1").header("Authorization", "Bearer " + empToken))
                .andExpect(status().isForbidden());

        // Employee can update own phone
        mockMvc.perform(put("/api/employees/me/phone")
                        .header("Authorization", "Bearer " + empToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"phone\":\"+91-9123456789\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.phone").value("+91-9123456789"));

        // SUPER_ADMIN cannot be assigned via user-roles endpoint
        mockMvc.perform(put("/api/access/users/2/roles")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"roles\":[\"SUPER_ADMIN\"]}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void shiftValidationAndAttendance() throws Exception {
        String hrToken = loginAndGetToken("hr@hrms.com", "Hr@12345");
        String empToken = loginAndGetToken("employee@hrms.com", "Employee@123");

        // Invalid shift: start == end
        mockMvc.perform(post("/api/shifts")
                        .header("Authorization", "Bearer " + hrToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"shiftName\":\"Bad Shift\",\"startTime\":\"09:00\",\"endTime\":\"09:00\",\"graceMinutes\":10}"))
                .andExpect(status().isBadRequest());

        // Attendance check-in & check-out
        mockMvc.perform(post("/api/attendance/check-in").header("Authorization", "Bearer " + empToken))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/attendance/check-in").header("Authorization", "Bearer " + empToken))
                .andExpect(status().isConflict());

        mockMvc.perform(post("/api/attendance/check-out").header("Authorization", "Bearer " + empToken))
                .andExpect(status().isOk());
    }

    @Test
    void payrollCalculationsAndTransitions() throws Exception {
        String hrToken = loginAndGetToken("hr@hrms.com", "Hr@12345");

        MvcResult res = mockMvc.perform(post("/api/payroll/generate")
                        .header("Authorization", "Bearer " + hrToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "employeeId": 4,
                                  "payrollMonth": "2026-12",
                                  "basicSalary": 70000.00,
                                  "allowances": 10000.00,
                                  "deductions": 5000.00
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.grossSalary").value(80000.00))
                .andExpect(jsonPath("$.netSalary").value(75000.00))
                .andExpect(jsonPath("$.paymentStatus").value("DRAFT"))
                .andExpect(jsonPath("$.paidAt").value(nullValue()))
                .andReturn();

        Long payrollId = objectMapper.readTree(res.getResponse().getContentAsString()).get("id").asLong();

        mockMvc.perform(post("/api/payroll/" + payrollId + "/process")
                        .header("Authorization", "Bearer " + hrToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.paymentStatus").value("PROCESSED"))
                .andExpect(jsonPath("$.paidAt").value(nullValue()));

        mockMvc.perform(post("/api/payroll/" + payrollId + "/pay")
                        .header("Authorization", "Bearer " + hrToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.paymentStatus").value("PAID"))
                .andExpect(jsonPath("$.paidAt").isNotEmpty());
    }
}
