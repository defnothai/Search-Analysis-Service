/*
 * @ {#} ApiResponse.java   1.0     9/24/2025
 *
 * Copyright (c) 2025 IUH. All rights reserved.
 */

package com.g8.productelasticsearch.dto.response;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.g8.productelasticsearch.exceptions.ErrorDetail;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
public class ApiResponse<T> {
    // Response status
    private boolean success;

    // HTTP status code
    private int statusCode;

    // Response message
    private String message;

    // Main data
    private T data;

    private ErrorDetail error;

    public static <T> ApiResponse<T> success(T data, String message) {
        return ApiResponse.<T>builder()
                .success(true)
                .statusCode(200)
                .message(message)
                .data(data)
                .build();
    }

    // Created response (201)
    public static <T> ApiResponse<T> created(T data, String message) {
        return ApiResponse.<T>builder()
                .success(true)
                .statusCode(201)
                .message(message)
                .data(data)
                .build();
    }

    // No content response (204)
    public static <T> ApiResponse<T> noContent(String message) {
        return ApiResponse.<T>builder()
                .success(true)
                .statusCode(204)
                .message(message)
                .build();
    }

    // Error responses
    public static <T> ApiResponse<T> error(String message, int statusCode) {
        return ApiResponse.<T>builder()
                .success(false)
                .statusCode(statusCode)
                .error(ErrorDetail.builder()
                        .code("ERROR_" + statusCode)
                        .message(message)
                        .build())
                .build();
    }
}

