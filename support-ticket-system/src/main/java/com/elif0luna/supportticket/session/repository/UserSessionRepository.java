package com.elif0luna.supportticket.session.repository;

import com.elif0luna.supportticket.session.model.UserSession;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.UUID;
import java.time.Instant;
import java.util.Optional;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import jakarta.persistence.LockModeType;

public interface UserSessionRepository extends JpaRepository<UserSession, UUID> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select session from UserSession session join fetch session.user where session.id = :id")
    Optional<UserSession> findByIdForUpdate(@Param("id") UUID id);

    @Query("""
            select case when count(session) > 0 then true else false end
            from UserSession session
            where session.id = :id
              and session.revokedAt is null
              and session.expiresAt > :now
              and session.user.status = com.elif0luna.supportticket.enums.UserStatus.ACTIVE
              and session.user.emailVerified = true
            """)
    boolean isActive(@Param("id") UUID id, @Param("now") Instant now);

    @Modifying
    @Query("update UserSession session set session.revokedAt = :revokedAt where session.user.id = :userId and session.revokedAt is null")
    int revokeAllForUser(@Param("userId") Long userId, @Param("revokedAt") Instant revokedAt);
}
