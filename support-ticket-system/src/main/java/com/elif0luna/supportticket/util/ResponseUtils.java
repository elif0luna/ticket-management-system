package com.elif0luna.supportticket.util;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import com.elif0luna.supportticket.response.ApiResponse;

public final class ResponseUtils {
    private ResponseUtils(){}

    public static <T> ResponseEntity<ApiResponse<T>> getResponse(HttpStatus httpStatus, String message, T response) {
        return ResponseEntity.status(httpStatus).body(new ApiResponse<>(httpStatus.value(), message, response));
    }
}
