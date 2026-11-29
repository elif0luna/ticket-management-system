package com.elif0luna.supportticket.service;

import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.elif0luna.supportticket.exception.InvalidAccountTokenException;
import com.elif0luna.supportticket.model.User;
import com.elif0luna.supportticket.session.TokenHash;
import com.elif0luna.supportticket.session.model.AccountToken;
import com.elif0luna.supportticket.session.model.AccountTokenPurpose;
import com.elif0luna.supportticket.session.repository.AccountTokenRepository;

@Service
public class AccountTokenService {
    private final AccountTokenRepository tokenRepository;
    private final SecureRandom secureRandom = new SecureRandom();

    public AccountTokenService(AccountTokenRepository tokenRepository) {
        this.tokenRepository = tokenRepository;
    }

    @Transactional
    public String issue(User user, AccountTokenPurpose purpose, Duration lifetime) {
        byte[] random = new byte[32];
        secureRandom.nextBytes(random);
        String rawToken = Base64.getUrlEncoder().withoutPadding().encodeToString(random);
        AccountToken token = new AccountToken();
        token.setUser(user);
        token.setTokenHash(TokenHash.sha256(rawToken));
        token.setPurpose(purpose);
        token.setExpiresAt(Instant.now().plus(lifetime));
        tokenRepository.save(token);
        return rawToken;
    }

    @Transactional
    public AccountToken consume(String rawToken, AccountTokenPurpose purpose) {
        if (rawToken == null || rawToken.isBlank()) {
            throw new InvalidAccountTokenException();
        }
        AccountToken token = tokenRepository.findByTokenHashAndPurposeForUpdate(TokenHash.sha256(rawToken), purpose)
                .orElseThrow(InvalidAccountTokenException::new);
        Instant now = Instant.now();
        if (token.getConsumedAt() != null || !token.getExpiresAt().isAfter(now)) {
            throw new InvalidAccountTokenException();
        }
        token.setConsumedAt(now);
        return tokenRepository.save(token);
    }
}
