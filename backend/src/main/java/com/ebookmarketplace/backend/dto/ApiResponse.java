package com.ebookmarketplace.backend.dto;

import java.time.Instant;
import java.util.List;

public record ApiResponse<T>(
        boolean success,
        String message,
        T data,
        List<String> errors,
        Instant timestamp,
        String errorCode
) {

    public ApiResponse(boolean success, String message, T data, List<String> errors, Instant timestamp) {
        this(success, message, data, errors, timestamp, null);
    }

    public static <T> ApiResponse<T> success(String message, T data) {
        return new ApiResponse<>(
                true,
                message,
                data,
                List.of(),
                Instant.now(),
                null
        );
    }

    public static <T> ApiResponse<T> failure(
            String message,
            List<String> errors
    ) {
        return new ApiResponse<>(
                false,
                message,
                null,
                errors,
                Instant.now(),
                null
        );
    }

    public static <T> ApiResponse<T> failure(String code, String message, List<String> errors) {
        return new ApiResponse<>(false, message, null, errors, Instant.now(), code);
    }
}
