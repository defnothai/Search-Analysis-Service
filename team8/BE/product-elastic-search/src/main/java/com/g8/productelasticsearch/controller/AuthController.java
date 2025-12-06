/*
 * @ {#} AuthController.java   1.0     9/25/2025
 *
 * Copyright (c) 2025 IUH. All rights reserved.
 */

package com.g8.productelasticsearch.controller;

import com.g8.productelasticsearch.dto.request.LoginRequest;
import com.g8.productelasticsearch.dto.request.RegisterRequest;
import com.g8.productelasticsearch.dto.response.ApiResponse;
import com.g8.productelasticsearch.dto.response.UserResponse;
import com.g8.productelasticsearch.entities.User;
import com.g8.productelasticsearch.service.ActivityLogService;
import com.g8.productelasticsearch.service.JwtService;
import com.g8.productelasticsearch.service.UserService;
import com.g8.productelasticsearch.util.SecurityContextHelper;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
@FieldDefaults(level = lombok.AccessLevel.PRIVATE, makeFinal = true)
public class AuthController {
    JwtService jwtService;
    UserService userService;
    ActivityLogService activityLogService;
    SecurityContextHelper securityContextHelper;

    @PostMapping("/register")
    public ResponseEntity<?> register(@RequestBody RegisterRequest request) {
        User user = null;
        try {
            if (userService.existsByUsername(request.username())) {
                activityLogService.logAuthActivityWithUser("REGISTER_FAILED", null,
                        "Username already exists: " + request.username(), false);
                return ResponseEntity.badRequest()
                        .body(ApiResponse.error("Username is already taken", 400));
            }
            if (userService.existsByEmail(request.email())) {
                activityLogService.logAuthActivityWithUser("REGISTER_FAILED", null,
                        "Email already exists: " + request.email(), false);
                return ResponseEntity.badRequest()
                        .body(ApiResponse.error("Email is already in use", 400));
            }

            user = userService.register(request);

            // Log successful registration with user object
            activityLogService.logAuthActivityWithUser("REGISTER_SUCCESS", user,
                    "User registered successfully", true);

            UserResponse userResponse = UserResponse.builder()
                    .id(user.getId())
                    .username(user.getUsername())
                    .email(user.getEmail())
                    .role(user.getRoles().stream().map(r -> r.getName().name()).collect(Collectors.joining(",")))
                    .build();

            return ResponseEntity.ok(ApiResponse.success(userResponse, "User registered successfully"));
        } catch (Exception e) {
            activityLogService.logAuthActivityWithUser("REGISTER_ERROR", user,
                    "Registration error: " + e.getMessage(), false);
            throw e;
        }
    }

    @PostMapping("/login")
    public ResponseEntity<?> login(@RequestBody LoginRequest request, HttpServletResponse response) {
        User user = null;
        try {
            user = userService.authenticate(request.username(), request.password());
            if (user == null) {
                activityLogService.logAuthActivityWithUser("LOGIN_FAILED", null,
                        "Invalid credentials for username: " + request.username(), false);
                return ResponseEntity.status(401)
                        .body(ApiResponse.error("Invalid credentials", 401));
            }

            userService.setAccessTokenCookie(response, user.getUsername());
            userService.setRefreshTokenCookie(response, user.getUsername());

            // Log successful login with user object
            activityLogService.logAuthActivityWithUser("LOGIN_SUCCESS", user,
                    "User logged in successfully", true);

            UserResponse userResponse = UserResponse.builder()
                    .id(user.getId())
                    .username(user.getUsername())
                    .email(user.getEmail())
                    .role(user.getRoles().stream().map(r -> r.getName().name()).collect(Collectors.joining(",")))
                    .build();

            return ResponseEntity.ok(ApiResponse.success(userResponse, "Login successful"));
        } catch (Exception e) {
            activityLogService.logAuthActivityWithUser("LOGIN_ERROR", user,
                    "Login error: " + e.getMessage(), false);
            throw e;
        }
    }

    @PostMapping("/refresh")
    public ResponseEntity<?> refreshToken(@CookieValue(value = "refresh_token", required = false) String refreshToken,
                                          HttpServletResponse response) {
        if (refreshToken == null || !jwtService.validateToken(refreshToken)
                || !"refresh_token".equals(jwtService.extractTokenType(refreshToken))) {
            return ResponseEntity.status(401)
                    .body(ApiResponse.error("Invalid refresh token", 401));
        }
        String username = jwtService.extractSubject(refreshToken);
        userService.setAccessTokenCookie(response, username);

        return ResponseEntity.ok(ApiResponse.success(null, "Access token refreshed"));
    }

    @PostMapping("/logout")
    public ResponseEntity<?> logout(HttpServletResponse response) {
        User currentUser = null;
        try {
            // Get user from SecurityContext before clearing cookies
            if (securityContextHelper.isAuthenticated()) {
                String username = securityContextHelper.getCurrentUsername();
                currentUser = userService.findByUsername(username).orElse(null);
            }

            userService.clearAuthCookies(response);

            // Log logout with user object
            activityLogService.logAuthActivityWithUser("LOGOUT_SUCCESS", currentUser,
                    "User logged out successfully", true);

            return ResponseEntity.ok(ApiResponse.success(null, "Logout successful"));
        } catch (Exception e) {
            activityLogService.logAuthActivityWithUser("LOGOUT_ERROR", currentUser,
                    "Logout error: " + e.getMessage(), false);
            throw e;
        }
    }
}

