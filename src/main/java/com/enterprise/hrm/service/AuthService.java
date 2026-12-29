package com.enterprise.hrm.service;

import com.enterprise.hrm.dto.AuthDtos.*;
import com.enterprise.hrm.entity.*;
import com.enterprise.hrm.entity.enums.EmploymentStatus;
import com.enterprise.hrm.entity.enums.RoleName;
import com.enterprise.hrm.entity.enums.UserStatus;
import com.enterprise.hrm.exception.*;
import com.enterprise.hrm.repository.*;
import com.enterprise.hrm.security.HrmUserDetails;
import com.enterprise.hrm.security.JwtService;
import com.enterprise.hrm.security.SecurityUtils;
import com.enterprise.hrm.security.TokenHashUtil;
import io.jsonwebtoken.Claims;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Set;

@Service
public class AuthService {

    private final AuthenticationManager authenticationManager;
    private final UserAccountRepository userAccountRepository;
    private final EmployeeRepository employeeRepository;
    private final RoleRepository roleRepository;
    private final InvitationTokenRepository invitationTokenRepository;
    private final RevokedTokenRepository revokedTokenRepository;
    private final PasswordResetTokenRepository passwordResetTokenRepository;
    private final JwtService jwtService;
    private final PasswordEncoder passwordEncoder;

    @Value("${app.invitation.expiration-hours:48}")
    private long invitationExpirationHours;

    public AuthService(
            AuthenticationManager authenticationManager,
            UserAccountRepository userAccountRepository,
            EmployeeRepository employeeRepository,
            RoleRepository roleRepository,
            InvitationTokenRepository invitationTokenRepository,
            RevokedTokenRepository revokedTokenRepository,
            PasswordResetTokenRepository passwordResetTokenRepository,
            JwtService jwtService,
            PasswordEncoder passwordEncoder) {
        this.authenticationManager = authenticationManager;
        this.userAccountRepository = userAccountRepository;
        this.employeeRepository = employeeRepository;
        this.roleRepository = roleRepository;
        this.invitationTokenRepository = invitationTokenRepository;
        this.revokedTokenRepository = revokedTokenRepository;
        this.passwordResetTokenRepository = passwordResetTokenRepository;
        this.jwtService = jwtService;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional
    public AuthUserResponse login(LoginRequest request) {
        Authentication auth = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(request.email().trim(), request.password()));

        HrmUserDetails details = (HrmUserDetails) auth.getPrincipal();
        UserAccount user = userAccountRepository.findById(details.getUserId())
                .orElseThrow(() -> new ResourceNotFoundException("User account not found."));

        user.setLastLoginAt(Instant.now());
        userAccountRepository.save(user);

        String token = jwtService.generateToken(details);
        Employee emp = user.getEmployee();

        return new AuthUserResponse(
                user.getId(),
                emp.getId(),
                emp.getEmployeeCode(),
                emp.getFullName(),
                user.getEmail(),
                user.getStatus().name(),
                user.getLastLoginAt(),
                details.getRoleNames(),
                details.getPermissionNames(),
                token
        );
    }

    @Transactional
    public void logout(String token) {
        if (token == null || token.isBlank()) {
            return;
        }
        try {
            Claims claims = jwtService.parseClaims(token);
            String jti = claims.getId();
            Instant exp = claims.getExpiration().toInstant();
            if (jti != null && !revokedTokenRepository.existsByJti(jti)) {
                revokedTokenRepository.save(new RevokedToken(jti, exp));
            }
        } catch (Exception ignored) {
            // Token already invalid/expired
        }
    }

    @Transactional(readOnly = true)
    public AuthUserResponse getCurrentUser() {
        HrmUserDetails details = SecurityUtils.getCurrentUser();
        UserAccount user = userAccountRepository.findById(details.getUserId())
                .orElseThrow(() -> new ResourceNotFoundException("User account not found."));
        Employee emp = user.getEmployee();
        return new AuthUserResponse(
                user.getId(),
                emp.getId(),
                emp.getEmployeeCode(),
                emp.getFullName(),
                user.getEmail(),
                user.getStatus().name(),
                user.getLastLoginAt(),
                details.getRoleNames(),
                details.getPermissionNames(),
                null
        );
    }

    @Transactional
    public void changePassword(ChangePasswordRequest request) {
        if (!request.newPassword().equals(request.confirmPassword())) {
            throw new BadRequestException("New password and confirmation do not match.");
        }
        HrmUserDetails details = SecurityUtils.getCurrentUser();
        UserAccount user = userAccountRepository.findById(details.getUserId())
                .orElseThrow(() -> new ResourceNotFoundException("User account not found."));

        if (!passwordEncoder.matches(request.currentPassword(), user.getPasswordHash())) {
            throw new BadRequestException("Current password is incorrect.");
        }
        user.setPasswordHash(passwordEncoder.encode(request.newPassword()));
        user.setTokenVersion(user.getTokenVersion() + 1); // Invalidate all active sessions
        userAccountRepository.save(user);
    }

    @Transactional(readOnly = true)
    public InvitationValidationResponse validateInvitation(String rawToken) {
        if (rawToken == null || rawToken.isBlank()) {
            return new InvitationValidationResponse(false, null, null, null, "Invitation token is required.");
        }
        String hash = TokenHashUtil.sha256(rawToken);
        InvitationToken token = invitationTokenRepository.findByTokenHash(hash).orElse(null);
        if (token == null || token.isInvalidated()) {
            return new InvitationValidationResponse(false, null, null, null, "Invalid or superseded invitation token.");
        }
        if (token.isUsed()) {
            return new InvitationValidationResponse(false, null, null, null, "Invitation token has already been used.");
        }
        if (token.getExpiresAt().isBefore(Instant.now())) {
            return new InvitationValidationResponse(false, null, null, null, "Invitation token has expired.");
        }
        Employee emp = token.getEmployee();
        return new InvitationValidationResponse(true, emp.getEmail(), emp.getFullName(), emp.getEmployeeCode(), "Valid invitation.");
    }

    @Transactional
    public void activateAccount(ActivateAccountRequest request) {
        if (!request.password().equals(request.confirmPassword())) {
            throw new BadRequestException("Password and confirmation do not match.");
        }
        String hash = TokenHashUtil.sha256(request.token());
        InvitationToken token = invitationTokenRepository.findByTokenHash(hash)
                .orElseThrow(() -> new BadRequestException("Invalid invitation token."));

        if (token.isInvalidated()) {
            throw new BadRequestException("This invitation token has been invalidated.");
        }
        if (token.isUsed()) {
            throw new BadRequestException("This invitation token has already been used.");
        }
        if (token.getExpiresAt().isBefore(Instant.now())) {
            throw new BadRequestException("This invitation token has expired.");
        }

        Employee emp = token.getEmployee();
        if (emp.getEmploymentStatus() != EmploymentStatus.INVITED) {
            throw new ConflictException("Employee is not in INVITED status.");
        }

        UserAccount user = userAccountRepository.findByEmployeeId(emp.getId())
                .orElseGet(() -> {
                    UserAccount ua = new UserAccount();
                    ua.setEmployee(emp);
                    ua.setEmail(emp.getEmail());
                    Role empRole = roleRepository.findByName(RoleName.EMPLOYEE)
                            .orElseThrow(() -> new IllegalStateException("EMPLOYEE role not found."));
                    ua.setRoles(Set.of(empRole));
                    return ua;
                });

        user.setPasswordHash(passwordEncoder.encode(request.password()));
        user.setStatus(UserStatus.ACTIVE);
        userAccountRepository.save(user);

        emp.setEmploymentStatus(EmploymentStatus.ACTIVE);
        employeeRepository.save(emp);

        token.setUsed(true);
        invitationTokenRepository.save(token);
    }

    @Transactional
    public String createInvitationTokenForEmployee(Employee emp) {
        invitationTokenRepository.invalidateActiveTokensForEmployee(emp.getId());
        String rawToken = TokenHashUtil.generateSecureToken();
        InvitationToken token = new InvitationToken();
        token.setEmployee(emp);
        token.setTokenHash(TokenHashUtil.sha256(rawToken));
        token.setExpiresAt(Instant.now().plus(invitationExpirationHours, ChronoUnit.HOURS));
        invitationTokenRepository.save(token);
        return rawToken;
    }

    @Transactional
    public String resendInvitation(Long employeeId) {
        Employee emp = employeeRepository.findById(employeeId)
                .orElseThrow(() -> new ResourceNotFoundException("Employee not found."));
        if (emp.getEmploymentStatus() != EmploymentStatus.INVITED) {
            throw new BadRequestException("Only INVITED employees can be re-invited. Use account reactivation for inactive employees.");
        }
        return createInvitationTokenForEmployee(emp);
    }

    @Transactional
    public String initiateForgotPassword(ForgotPasswordRequest request) {
        UserAccount user = userAccountRepository.findByEmailIgnoreCase(request.email().trim())
                .orElse(null);
        if (user == null || user.getStatus() != UserStatus.ACTIVE) {
            // Do not reveal whether email exists
            return null;
        }
        String rawToken = TokenHashUtil.generateSecureToken();
        PasswordResetToken resetToken = new PasswordResetToken();
        resetToken.setUserAccount(user);
        resetToken.setTokenHash(TokenHashUtil.sha256(rawToken));
        resetToken.setExpiresAt(Instant.now().plus(2, ChronoUnit.HOURS));
        passwordResetTokenRepository.save(resetToken);
        return rawToken;
    }

    @Transactional
    public void resetPassword(ResetPasswordRequest request) {
        if (!request.newPassword().equals(request.confirmPassword())) {
            throw new BadRequestException("Password and confirmation do not match.");
        }
        String hash = TokenHashUtil.sha256(request.token());
        PasswordResetToken resetToken = passwordResetTokenRepository.findByTokenHash(hash)
                .orElseThrow(() -> new BadRequestException("Invalid password reset token."));

        if (resetToken.isUsed() || resetToken.getExpiresAt().isBefore(Instant.now())) {
            throw new BadRequestException("Password reset token is expired or already used.");
        }

        UserAccount user = resetToken.getUserAccount();
        user.setPasswordHash(passwordEncoder.encode(request.newPassword()));
        user.setTokenVersion(user.getTokenVersion() + 1);
        userAccountRepository.save(user);

        resetToken.setUsed(true);
        passwordResetTokenRepository.save(resetToken);
    }
}
