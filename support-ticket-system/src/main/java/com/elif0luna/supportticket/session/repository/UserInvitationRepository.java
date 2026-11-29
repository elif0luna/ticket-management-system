package com.elif0luna.supportticket.session.repository;

import java.time.Instant;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.elif0luna.supportticket.session.model.UserInvitation;

import jakarta.persistence.LockModeType;

public interface UserInvitationRepository extends JpaRepository<UserInvitation, Long> {
    Optional<UserInvitation> findByTokenHash(String tokenHash);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select invitation from UserInvitation invitation where invitation.tokenHash = :tokenHash")
    Optional<UserInvitation> findByTokenHashForUpdate(@Param("tokenHash") String tokenHash);

    @Modifying
    @Query("""
            update UserInvitation invitation
            set invitation.revokedAt = :now
            where invitation.email = :email
                and invitation.consumedAt is null
                and invitation.revokedAt is null
            """)
    int revokePendingForEmail(@Param("email") String email, @Param("now") Instant now);
}
