package com.elif0luna.supportticket.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix="app.security.jwt")
public class JwtProperties {
    private String secret;
    private String previousSecret;
    private String keyId = "current";
    private String previousKeyId;
    private String issuer;
    private String audience;
    private long accessTokenTtlSeconds = 600;
    private long refreshTokenTtlSeconds = 2_592_000;

    public String getSecret() {
        return secret;
    }
    public void setSecret(String secret) {
        this.secret = secret;
    }
    public String getPreviousSecret() {
        return previousSecret;
    }
    public void setPreviousSecret(String previousSecret) {
        this.previousSecret = previousSecret;
    }
    public String getKeyId() {
        return keyId;
    }
    public void setKeyId(String keyId) {
        this.keyId = keyId;
    }
    public String getPreviousKeyId() {
        return previousKeyId;
    }
    public void setPreviousKeyId(String previousKeyId) {
        this.previousKeyId = previousKeyId;
    }
    public String getIssuer() {
        return issuer;
    }
    public void setIssuer(String issuer) {
        this.issuer = issuer;
    }
    public String getAudience() {
        return audience;
    }
    public void setAudience(String audience) {
        this.audience = audience;
    }
    public long getAccessTokenTtlSeconds() {
        return accessTokenTtlSeconds;
    }
    public void setAccessTokenTtlSeconds(long accessTokenTtlSeconds) {
        this.accessTokenTtlSeconds = accessTokenTtlSeconds;
    }
    public long getRefreshTokenTtlSeconds() {
        return refreshTokenTtlSeconds;
    }
    public void setRefreshTokenTtlSeconds(long refreshTokenTtlSeconds) {
        this.refreshTokenTtlSeconds = refreshTokenTtlSeconds;
    }
}
