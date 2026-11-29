package com.elif0luna.supportticket.exception;

import java.util.HashMap;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus; 
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import com.elif0luna.supportticket.response.ApiResponse;
import com.elif0luna.supportticket.util.ResponseUtils;



@RestControllerAdvice 
public class GlobalExceptionHandler {
    private static final Logger logger = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiResponse<Map<String, String>>> handleValidationException(MethodArgumentNotValidException exception) {
        Map<String, String> errors = new HashMap<>();
        exception.getBindingResult().getFieldErrors().forEach(error -> errors.put(error.getField(), error.getDefaultMessage()));
        return ResponseUtils.getResponse(HttpStatus.BAD_REQUEST, "Validation failed", errors);
    }
    @ExceptionHandler({UserAlreadyExistsException.class, CategoryAlreadyExistsException.class})
	public ResponseEntity<ApiResponse<Void>> handleUserAlreadyExistException(RuntimeException exception){
		return ResponseUtils.getResponse(HttpStatus.CONFLICT, exception.getMessage(), null);
	}
	
	@ExceptionHandler(ResourceNotFoundException.class)
	public ResponseEntity<ApiResponse<Void>> handleUserNotFoundException(ResourceNotFoundException exception){		
		return ResponseUtils.getResponse(HttpStatus.NOT_FOUND, exception.getMessage(), null);
	}

	@ExceptionHandler ({InvalidTicketStatusException.class, InvalidTicketAssignmentException.class, InvalidCommentVisibilityException.class, IllegalArgumentException.class})
	public ResponseEntity<ApiResponse<Void>> handleBadRequestException(RuntimeException exception){		
		return ResponseUtils.getResponse(HttpStatus.BAD_REQUEST, exception.getMessage(), null);
	}
	
	@ExceptionHandler (AuthenticationException.class)
	public ResponseEntity<ApiResponse<Void>> handleAuthenticationException(AuthenticationException ex){		
		return ResponseUtils.getResponse(HttpStatus.UNAUTHORIZED, "Invalid credentials", null);
	}

	@ExceptionHandler (AccessDeniedException.class)
	public ResponseEntity<ApiResponse<Void>> handleAuthorizationDeniedException(
			AccessDeniedException ex, jakarta.servlet.http.HttpServletRequest request){
		Object principal = org.springframework.security.core.context.SecurityContextHolder
				.getContext().getAuthentication() == null ? "anonymous"
				: org.springframework.security.core.context.SecurityContextHolder
						.getContext().getAuthentication().getPrincipal();
		String actor = principal instanceof org.springframework.security.oauth2.jwt.Jwt jwt
				? jwt.getSubject() : "anonymous";
		logger.warn("AUTH_PERMISSION_DENIED method={} path={} principal={}",
				request.getMethod(), request.getRequestURI(), actor);
		return ResponseUtils.getResponse(HttpStatus.FORBIDDEN, "You are not authorized to access this resource", null);
	}

	@ExceptionHandler ({InvalidRefreshTokenException.class, RefreshTokenReuseException.class})
	public ResponseEntity<ApiResponse<Void>> handleRefreshTokenException(RuntimeException exception) {
		return ResponseUtils.getResponse(HttpStatus.UNAUTHORIZED, exception.getMessage(), null);
	}

	@ExceptionHandler (InvalidAccountTokenException.class)
	public ResponseEntity<ApiResponse<Void>> handleInvalidAccountToken(InvalidAccountTokenException exception) {
		return ResponseUtils.getResponse(HttpStatus.BAD_REQUEST, exception.getMessage(), null);
	}

	@ExceptionHandler (InvalidCsrfTokenException.class)
	public ResponseEntity<ApiResponse<Void>> handleInvalidCsrfToken(InvalidCsrfTokenException exception) {
		return ResponseUtils.getResponse(HttpStatus.FORBIDDEN, exception.getMessage(), null);
	}

	@ExceptionHandler (EmailDeliveryException.class)
	public ResponseEntity<ApiResponse<Void>> handleEmailDelivery(EmailDeliveryException exception) {
		return ResponseUtils.getResponse(HttpStatus.SERVICE_UNAVAILABLE, exception.getMessage(), null);
	}

	@ExceptionHandler(Exception.class)
	public ResponseEntity<ApiResponse<Void>> handleException(Exception exception){
		logger.error("An unexpected error occurred ", exception);
		return ResponseUtils.getResponse(HttpStatus.INTERNAL_SERVER_ERROR, "There is some issue at server side, please contact admin.", null);
	}
}
