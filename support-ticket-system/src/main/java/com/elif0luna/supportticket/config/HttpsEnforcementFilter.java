package com.elif0luna.supportticket.config;

import java.io.IOException;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 10)
public class HttpsEnforcementFilter extends OncePerRequestFilter {
    private final boolean requireHttps;

    public HttpsEnforcementFilter(@Value("${app.security.require-https:true}") boolean requireHttps) {
        this.requireHttps = requireHttps;
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain) throws ServletException, IOException {
        if (requireHttps && !request.isSecure()) {
            response.setStatus(426);
            response.setContentType("application/json");
            response.setHeader("Upgrade", "TLS/1.2, HTTP/1.1");
            response.getWriter().write(
                    "{\"status\":426,\"message\":\"HTTPS is required.\",\"data\":null}");
            return;
        }
        filterChain.doFilter(request, response);
    }
}
