package com.elif0luna.supportticket.exception;

import java.util.HashMap;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus; 
import org.springframework.http.ResponseEntity;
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
    @ExceptionHandler(UserAlreadyExistsException.class)
	public ResponseEntity<ApiResponse<Void>> handleUserAlreadyExistException(UserAlreadyExistsException exception){
		return ResponseUtils.getResponse(HttpStatus.CONFLICT, exception.getMessage(), null);
	}
	
	@ExceptionHandler(UserNotFoundException.class)
	public ResponseEntity<ApiResponse<Void>> handleUserNotFoundException(UserNotFoundException exception){		
		return ResponseUtils.getResponse(HttpStatus.NOT_FOUND, exception.getMessage(), null);
	}

    @ExceptionHandler (CategoryAlreadyExistsException.class)
    public ResponseEntity<ApiResponse<Void>> handleCategoryAlreadyExistsException(CategoryAlreadyExistsException exception){
        return ResponseUtils.getResponse(HttpStatus.CONFLICT, exception.getMessage(), null);
    }

    @ExceptionHandler(CategoryNotFoundException.class)
	public ResponseEntity<ApiResponse<Void>> handleCategoryNotFoundException(CategoryNotFoundException exception){		
		return ResponseUtils.getResponse(HttpStatus.NOT_FOUND, exception.getMessage(), null);
	}
	@ExceptionHandler (InvalidTicketStatusException.class)
	public ResponseEntity<ApiResponse<Void>> handleInvalidTicketStatusException(InvalidTicketStatusException exception){		
		return ResponseUtils.getResponse(HttpStatus.BAD_REQUEST, exception.getMessage(), null);
	}

	@ExceptionHandler (TicketNotFoundExcecption.class)
	public ResponseEntity<ApiResponse<Void>> handleTicketNotFoundException(TicketNotFoundExcecption exception){		
		return ResponseUtils.getResponse(HttpStatus.NOT_FOUND, exception.getMessage(), null);
	}

	@ExceptionHandler (InvalidTicketAssignmentException.class)
	public ResponseEntity<ApiResponse<Void>> handleInvalidTicketAssignmentException(InvalidTicketAssignmentException exception){		
		return ResponseUtils.getResponse(HttpStatus.BAD_REQUEST, exception.getMessage(), null);
	}

	@ExceptionHandler (IllegalArgumentException.class)
	public ResponseEntity<ApiResponse<Void>> handleIllegalArgumentException(IllegalArgumentException exception){
		return ResponseUtils.getResponse(HttpStatus.BAD_REQUEST, exception.getMessage(), null);
	}
	
	@ExceptionHandler(Exception.class)
	public ResponseEntity<ApiResponse<Void>> handleException(Exception exception){
		logger.error("An unexpected error occurred ", exception);
		return ResponseUtils.getResponse(HttpStatus.INTERNAL_SERVER_ERROR, "There is some issue at server side, please contact admin.", null);
	}
}
