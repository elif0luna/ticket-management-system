package com.elif0luna.supportticket.config;

import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.UUID;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter;

import com.elif0luna.supportticket.session.repository.UserSessionRepository;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.jwk.JWK;
import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.OctetSequenceKey;
import com.nimbusds.jose.jwk.source.ImmutableJWKSet;
import com.nimbusds.jose.proc.JWSVerificationKeySelector;
import com.nimbusds.jose.proc.SecurityContext;
import com.nimbusds.jwt.proc.DefaultJWTProcessor;

@Configuration
@EnableConfigurationProperties(JwtProperties.class)
public class JwtConfig {
    private static final String INVALID_TOKEN = "Invalid bearer token";

    @Bean
    public JwtEncoder jwtEncoder(JwtProperties properties) {
        return new NimbusJwtEncoder(new ImmutableJWKSet<>(new JWKSet(keyRing(properties))));
    }

    @Bean
    public JwtDecoder jwtDecoder(JwtProperties properties, UserSessionRepository sessions) {
        List<JWK> keys = keyRing(properties);
        DefaultJWTProcessor<SecurityContext> processor = new DefaultJWTProcessor<>();
        processor.setJWSKeySelector(new JWSVerificationKeySelector<>(
                JWSAlgorithm.HS256,
                new ImmutableJWKSet<>(new JWKSet(keys))));
        NimbusJwtDecoder decoder = new NimbusJwtDecoder(processor);
        OAuth2TokenValidator<Jwt> audienceValidator = token ->
                token.getAudience().contains(properties.getAudience())
                        ? OAuth2TokenValidatorResult.success()
                        : OAuth2TokenValidatorResult.failure(new OAuth2Error("invalid_token", INVALID_TOKEN, null));
        OAuth2TokenValidator<Jwt> sessionValidator = token -> {
            try {
                UUID sessionId = UUID.fromString(token.getClaimAsString("sid"));
                return sessions.isActive(sessionId, java.time.Instant.now())
                        ? OAuth2TokenValidatorResult.success()
                        : OAuth2TokenValidatorResult.failure(new OAuth2Error("invalid_token", INVALID_TOKEN, null));
            } catch (RuntimeException exception) {
                return OAuth2TokenValidatorResult.failure(new OAuth2Error("invalid_token", INVALID_TOKEN, null));
            }
        };
        decoder.setJwtValidator(new DelegatingOAuth2TokenValidator<>(
                JwtValidators.createDefaultWithIssuer(properties.getIssuer()),
                audienceValidator,
                sessionValidator));
        return decoder;
    }

    @Bean
    public JwtAuthenticationConverter jwtAuthenticationConverter() {
        JwtGrantedAuthoritiesConverter authoritiesConverter = new JwtGrantedAuthoritiesConverter();
        authoritiesConverter.setAuthoritiesClaimName("roles");
        authoritiesConverter.setAuthorityPrefix("");
        JwtAuthenticationConverter converter = new JwtAuthenticationConverter();
        converter.setJwtGrantedAuthoritiesConverter(authoritiesConverter);
        return converter;
    }

    private List<JWK> keyRing(JwtProperties properties) {
        if (properties.getIssuer() == null || properties.getIssuer().isBlank()
                || properties.getAudience() == null || properties.getAudience().isBlank()
                || properties.getKeyId() == null || properties.getKeyId().isBlank()) {
            throw new IllegalStateException("JWT issuer, audience, and active key id must be configured.");
        }
        if (properties.getAccessTokenTtlSeconds() < 60 || properties.getAccessTokenTtlSeconds() > 900
                || properties.getRefreshTokenTtlSeconds() <= properties.getAccessTokenTtlSeconds()) {
            throw new IllegalStateException("Access tokens must last 60-900 seconds and refresh tokens must last longer.");
        }
        List<JWK> keys = new ArrayList<>();
        keys.add(key(properties.getSecret(), properties.getKeyId()));
        boolean hasPreviousSecret = properties.getPreviousSecret() != null && !properties.getPreviousSecret().isBlank();
        boolean hasPreviousId = properties.getPreviousKeyId() != null && !properties.getPreviousKeyId().isBlank();
        if (hasPreviousSecret != hasPreviousId) {
            throw new IllegalStateException("Both previous JWT key id and secret must be configured together.");
        }
        if (hasPreviousSecret) {
            if (properties.getPreviousKeyId().equals(properties.getKeyId())) {
                throw new IllegalStateException("Active and previous JWT key ids must be different.");
            }
            keys.add(key(properties.getPreviousSecret(), properties.getPreviousKeyId()));
        }
        return keys;
    }

    private JWK key(String encodedSecret, String keyId) {
        if (encodedSecret == null || encodedSecret.isBlank()) {
            throw new IllegalStateException("JWT signing secret is not configured.");
        }
        try {
            byte[] secret = Base64.getDecoder().decode(encodedSecret);
            if (secret.length < 32) {
                throw new IllegalStateException("JWT signing secrets must contain at least 32 bytes.");
            }
            return new OctetSequenceKey.Builder(secret)
                    .keyID(keyId)
                    .algorithm(JWSAlgorithm.HS256)
                    .build();
        } catch (IllegalArgumentException exception) {
            throw new IllegalStateException("JWT signing secret must be valid Base64.", exception);
        }
    }
}
