package com.pivot.domain.auth.repository;

import com.pivot.domain.auth.entity.LoginSession;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import java.util.Optional;

public interface LoginSessionRepository extends JpaRepository<LoginSession, String> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select s from LoginSession s where s.id = :id")
    Optional<LoginSession> findLocked(@Param("id") String id);
}
