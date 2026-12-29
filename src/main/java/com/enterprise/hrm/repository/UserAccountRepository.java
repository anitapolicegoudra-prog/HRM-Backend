package com.enterprise.hrm.repository;

import com.enterprise.hrm.entity.UserAccount;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.Optional;

public interface UserAccountRepository extends JpaRepository<UserAccount, Long> {
    Optional<UserAccount> findByEmailIgnoreCase(String email);
    Optional<UserAccount> findByEmployeeId(Long employeeId);
    boolean existsByEmailIgnoreCase(String email);

    @Query("SELECT u FROM UserAccount u LEFT JOIN FETCH u.roles r LEFT JOIN FETCH r.permissions LEFT JOIN FETCH u.employee WHERE LOWER(u.email) = LOWER(:email)")
    Optional<UserAccount> findByEmailWithRolesAndPermissions(String email);
}
