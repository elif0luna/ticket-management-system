package com.elif0luna.supportticket.config;

import org.springframework.stereotype.Component;
import tools.jackson.databind.ObjectMapper;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.web.access.AccessDeniedHandler;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.ServletException;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import com.elif0luna.supportticket.response.ApiResponse;
import java.io.IOException;
import tools.jackson.core.JacksonException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Component 
public class SecurityExceptionHandler implements AuthenticationEntryPoint, AccessDeniedHandler{
    private static final Logger logger = LoggerFactory.getLogger(SecurityExceptionHandler.class);
    private final ObjectMapper objectMapper;
    
    public SecurityExceptionHandler(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    private void writeResponse(
        HttpServletResponse response,
        HttpStatus status,
        String message) throws JacksonException, IOException
    {
        response.setStatus(status.value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        ApiResponse<Void> apiResponse = new ApiResponse<>(status.value(), message, null);
        objectMapper.writeValue(response.getOutputStream(), apiResponse);
    }

    @Override
    public void handle(HttpServletRequest request, HttpServletResponse response, AccessDeniedException accessDeniedException) throws IOException, ServletException {
        logger.warn("AUTH_PERMISSION_DENIED method={} path={} principal={}",
                request.getMethod(), request.getRequestURI(), safePrincipal());
        writeResponse(response, HttpStatus.FORBIDDEN, "Access Denied");
    }

    @Override
    public void commence(HttpServletRequest request, HttpServletResponse response, AuthenticationException authException) throws IOException, ServletException {
        writeResponse(response, HttpStatus.UNAUTHORIZED, "Authentication Required");
    }

    private String safePrincipal() {
        Object principal = org.springframework.security.core.context.SecurityContextHolder
                .getContext().getAuthentication() == null
                        ? null
                        : org.springframework.security.core.context.SecurityContextHolder
                                .getContext().getAuthentication().getPrincipal();
        if (principal instanceof org.springframework.security.oauth2.jwt.Jwt jwt) {
            return jwt.getSubject();
        }
        return "anonymous";
    }
}
