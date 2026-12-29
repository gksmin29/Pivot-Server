package com.pivot.domain.auth.repository;

import com.pivot.domain.auth.entity.LoginAttempt;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;

public interface LoginAttemptRepository extends JpaRepository<LoginAttempt, String> {
    @Modifying
    @Query(value = "INSERT IGNORE INTO login_attempt (email, failures) VALUES (:email, 0)", nativeQuery = true)
    void ensureExists(@Param("email") String email);
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select a from LoginAttempt a where a.email = :email")
    LoginAttempt findLocked(@Param("email") String email);
}
