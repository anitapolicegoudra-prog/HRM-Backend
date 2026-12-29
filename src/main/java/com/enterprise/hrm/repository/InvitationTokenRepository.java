package com.enterprise.hrm.repository;

import com.enterprise.hrm.entity.InvitationToken;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface InvitationTokenRepository extends JpaRepository<InvitationToken, Long> {
    Optional<InvitationToken> findByTokenHash(String tokenHash);

    @Modifying
    @Query("UPDATE InvitationToken t SET t.invalidated = true WHERE t.employee.id = :employeeId AND t.used = false AND t.invalidated = false")
    void invalidateActiveTokensForEmployee(@Param("employeeId") Long employeeId);
}
