/*
 * @ {#} UserService.java   1.0     9/25/2025
 *
 * Copyright (c) 2025 IUH. All rights reserved.
 */

package com.g8.productelasticsearch.service;

import com.g8.productelasticsearch.dto.request.RegisterRequest;
import com.g8.productelasticsearch.entities.Role;
import com.g8.productelasticsearch.entities.User;
import com.g8.productelasticsearch.enums.UserRole;
import com.g8.productelasticsearch.repository.jpa.UserJpaRepository;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.Optional;
import java.util.Set;

/*
 * @description:
 * @author: Nguyen Tan Thai Duong
 * @date:   9/25/2025
 * @version:    1.0
 */
@RequiredArgsConstructor
@Service
@FieldDefaults(level = lombok.AccessLevel.PRIVATE, makeFinal = true)
public class UserService {
    UserJpaRepository userJpaRepository;
    PasswordEncoder passwordEncoder;
    JwtService jwtService;
    RoleService roleService;
    TokenService tokenService;

    public User authenticate(String username, String password) {
        User user = userJpaRepository.findByUsername(username).orElse(null);
        if (user == null) return null;
        if (!passwordEncoder.matches(password, user.getPassword())) return null;
        return user;
    }

    public boolean existsByUsername(String username) {
        return userJpaRepository.existsByUsername(username);
    }

    public boolean existsByEmail(String email) {
        return userJpaRepository.existsByEmail(email);
    }

    public User register(RegisterRequest request) {
        Role userRole = roleService.findByName(UserRole.USER);
        User user = User.builder()
                .username(request.username())
                .password(passwordEncoder.encode(request.password()))
                .email(request.email())
                .roles(Set.of(userRole))
                .build();
        return userJpaRepository.save(user);
    }

    // Tạo cookie access token
    public void setAccessTokenCookie(HttpServletResponse response, String username) {
        String accessToken = jwtService.generateJwtToken(username);
        Cookie accessCookie = new Cookie("access_token", accessToken);
        accessCookie.setHttpOnly(true);
        accessCookie.setPath("/");
        accessCookie.setMaxAge(5 * 60);
        response.addCookie(accessCookie);
    }

    // Tạo cookie refresh token
    public void setRefreshTokenCookie(HttpServletResponse response, String username) {
        User user = userJpaRepository.findByUsername(username).orElseThrow();
        String refreshToken = jwtService.generateRefreshToken(username);
        tokenService.saveRefreshToken(user, refreshToken);
        Cookie refreshCookie = new Cookie("refresh_token", refreshToken);
        refreshCookie.setHttpOnly(true);
        refreshCookie.setPath("/");
        refreshCookie.setMaxAge(7 * 24 * 60 * 60);
        response.addCookie(refreshCookie);
    }

    // Xóa cả hai cookie
    public void clearAuthCookies(HttpServletResponse response) {
        Cookie accessCookie = new Cookie("access_token", "");
        accessCookie.setHttpOnly(true);
        accessCookie.setPath("/");
        accessCookie.setMaxAge(0);
        response.addCookie(accessCookie);

        Cookie refreshCookie = new Cookie("refresh_token", "");
        refreshCookie.setHttpOnly(true);
        refreshCookie.setPath("/");
        refreshCookie.setMaxAge(0);
        response.addCookie(refreshCookie);
    }


    public Optional<User> findByUsername(String username) {
        return userJpaRepository.findByUsername(username);
    }
}

