package com.elif0luna.supportticket.session.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.elif0luna.supportticket.session.model.AccountToken;
import com.elif0luna.supportticket.session.model.AccountTokenPurpose;

import jakarta.persistence.LockModeType;

public interface AccountTokenRepository extends JpaRepository<AccountToken, Long> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select token from AccountToken token join fetch token.user where token.tokenHash = :tokenHash and token.purpose = :purpose")
    Optional<AccountToken> findByTokenHashAndPurposeForUpdate(
            @Param("tokenHash") String tokenHash,
            @Param("purpose") AccountTokenPurpose purpose);
}
