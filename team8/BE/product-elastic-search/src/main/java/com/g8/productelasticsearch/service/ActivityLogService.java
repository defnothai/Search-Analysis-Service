/*
 * @ {#} ActivityLogService.java   1.0     10/12/2025
 *
 * Copyright (c) 2025 IUH. All rights reserved.
 */

package com.g8.productelasticsearch.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.g8.productelasticsearch.entities.User;
import com.g8.productelasticsearch.util.SecurityContextHelper;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.web.context.request.RequestAttributes;
import org.springframework.web.context.request.RequestContextHolder;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

/*
 * @description:
 * @author: Nguyen Tan Thai Duong
 * @date:   10/12/2025
 * @version:    1.0
 */
@Service
@RequiredArgsConstructor
@Slf4j
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class ActivityLogService {
    CloudWatchService cloudWatchService;
    SecurityContextHelper securityContextHelper;
    ObjectMapper objectMapper;

    /**
     * Log auth activities with specific user information
     */
    public void logAuthActivityWithUser(String action, User user, String details, boolean success) {
        try {
            Map<String, Object> logData = createAuthLogData(action, user, details, success);
            String logMessage = objectMapper.writeValueAsString(logData);
            cloudWatchService.logMessageToCloudWatch(logMessage);
            log.info("Auth activity logged: {} for user: {}", action, user != null ? user.getUsername() : "unknown");
        } catch (Exception e) {
            log.error("Failed to log auth activity: {} for user: {}", action, user != null ? user.getUsername() : "unknown", e);
        }
    }

    /**
     * Log general activities
     */
    public void logActivity(String action, String resource, Object resourceId,
                            String details, Map<String, Object> additionalData) {
        try {
            Map<String, Object> logData = createGeneralActivityLogData(action, resource, resourceId, details, additionalData);
            String logMessage = objectMapper.writeValueAsString(logData);
            cloudWatchService.logMessageToCloudWatch(logMessage);
            log.info("Activity logged: {} on {} (ID: {})", action, resource, resourceId);
        } catch (Exception e) {
            log.error("Failed to log activity: {} on {}", action, resource, e);
        }
    }

    /**
     * Log resource activities
     */
    public void logResourceActivity(String action, String resource, Object resourceId,
                                    String details, Object data) {
        Map<String, Object> additionalData = new HashMap<>();
        if (data != null) {
            additionalData.put("data", data);
        }
        logActivity(action, resource, resourceId, details, additionalData);
    }

    /**
     * Log bulk activities
     */
    public void logBulkActivity(String action, String resource, int count, String details) {
        Map<String, Object> additionalData = new HashMap<>();
        additionalData.put("count", count);
        logActivity(action, resource, "BULK", details, additionalData);
    }

    /**
     * Create auth log data with User object
     */
    private Map<String, Object> createAuthLogData(String action, User user, String details, boolean success) {
        Map<String, Object> logData = new HashMap<>();

        // Basic activity info
        logData.put("action", action);
        logData.put("resource", "AUTH");
        logData.put("resourceId", user != null ? user.getUsername() : "unknown");
        logData.put("details", details);
        logData.put("timestamp", LocalDateTime.now().toString());
        logData.put("success", success);

        // User context - use user object instead of SecurityContext
        if (user != null) {
            logData.put("userId", user.getId());
            logData.put("username", user.getUsername());
            logData.put("userRole", getUserRoleFromUser(user));
        } else {
            logData.put("userId", null);
            logData.put("username", "unknown");
            logData.put("userRole", "ANONYMOUS");
        }

        // Session and source info
        addCommonLogFields(logData);

        return logData;
    }

    /**
     * Create general activity log data
     */
    private Map<String, Object> createGeneralActivityLogData(String action, String resource,
                                                             Object resourceId, String details,
                                                             Map<String, Object> additionalData) {
        Map<String, Object> logData = new HashMap<>();

        // Basic activity info
        logData.put("action", action);
        logData.put("resource", resource);
        logData.put("resourceId", resourceId);
        logData.put("details", details);
        logData.put("timestamp", LocalDateTime.now().toString());

        // User context from SecurityContext
        if (securityContextHelper.isAuthenticated()) {
            logData.put("userId", securityContextHelper.getCurrentUserId());
            logData.put("username", securityContextHelper.getCurrentUsername());
            logData.put("userRole", getCurrentUserRole());
        } else {
            logData.put("userId", null);
            logData.put("username", "anonymous");
            logData.put("userRole", "ANONYMOUS");
        }

        // Session and source info
        addCommonLogFields(logData);

        // Additional data
        if (additionalData != null && !additionalData.isEmpty()) {
            logData.putAll(additionalData);
        }

        return logData;
    }

    /**
     * Add common fields to log data
     */
    private void addCommonLogFields(Map<String, Object> logData) {
        // Session info
        String sessionId = Optional.ofNullable(RequestContextHolder.getRequestAttributes())
                .map(attr -> (String) attr.getAttribute("sid", RequestAttributes.SCOPE_REQUEST))
                .orElse(generateSessionId());
        logData.put("sessionId", sessionId);

        // Source info
        logData.put("source", "product-search-api");
        logData.put("logType", "activity_log");
    }

    /**
     * Get user role from User entity
     */
    private String getUserRoleFromUser(User user) {
        if (user.getRoles() == null || user.getRoles().isEmpty()) {
            return "USER";
        }
        return user.getRoles().iterator().next().getName().name();
    }

    /**
     * Get current user role from SecurityContext
     */
    private String getCurrentUserRole() {
        if (securityContextHelper.isAdmin()) return "ADMIN";
        if (securityContextHelper.isUser()) return "USER";
        return "ANONYMOUS";
    }

    /**
     * Generate session ID if not available
     */
    private String generateSessionId() {
        return java.util.UUID.randomUUID().toString();
    }

}

