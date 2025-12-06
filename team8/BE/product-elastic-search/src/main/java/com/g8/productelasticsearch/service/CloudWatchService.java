/*
 * @ {#} CloudWatchService.java   1.0     10/4/2025
 *
 * Copyright (c) 2025 IUH. All rights reserved.
 */

package com.g8.productelasticsearch.service;

import com.amazonaws.services.logs.AWSLogs;
import com.amazonaws.services.logs.model.*;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.g8.productelasticsearch.document.SearchLogCloudWatchDocument;
import com.g8.productelasticsearch.dto.request.SearchRequestParameters;
import com.g8.productelasticsearch.dto.response.SearchResponse;
import com.g8.productelasticsearch.entities.User;
import com.g8.productelasticsearch.repository.jpa.UserJpaRepository;
import com.g8.productelasticsearch.util.SecurityContextHelper;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.elasticsearch.core.ElasticsearchOperations;
import org.springframework.stereotype.Service;
import org.springframework.web.context.request.RequestAttributes;
import org.springframework.web.context.request.RequestContextHolder;

import java.time.LocalDateTime;
import java.util.*;

/*
 * @description:
 * @author: Nguyen Tan Thai Duong
 * @date:   10/4/2025
 * @version:    1.0
 */
@Service
@RequiredArgsConstructor
@Slf4j
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class CloudWatchService {
    AWSLogs awsLogs;
    ObjectMapper objectMapper;
    SecurityContextHelper securityContextHelper;
    UserJpaRepository userJpaRepository;
    ElasticsearchOperations elasticsearchOperations;


    private static String logGroupName = "productes";
    private static String logStreamName = "productes-stream";

    // Hàm để ghi log vào CloudWatch Logs
    public void logMessageToCloudWatch(String message) {
        try {
            // Ensure log group exists
            ensureLogGroupExists();

            // Ensure log stream exists
            ensureLogStreamExists();

            // Create log event
            InputLogEvent logEvent = new InputLogEvent()
                    .withMessage(message)
                    .withTimestamp(System.currentTimeMillis());

            // Get sequence token
            String sequenceToken = getSequenceToken();

            // Put log event
            PutLogEventsRequest request = new PutLogEventsRequest()
                    .withLogGroupName(logGroupName)
                    .withLogStreamName(logStreamName)
                    .withLogEvents(logEvent);

            if (sequenceToken != null) {
                request.setSequenceToken(sequenceToken);
            }

            awsLogs.putLogEvents(request);
            log.info("Successfully logged message to CloudWatch: {}", message);

        } catch (Exception e) {
            log.error("Failed to log message to CloudWatch: {}", message, e);
        }
    }

    // Hàm để ghi log hoạt động tìm kiếm
    public void logSearchActivity(SearchRequestParameters parameters, SearchResponse response, long executionTimeMs) {
        try {
            // Create search log data
            Map<String, Object> searchLogData = createSearchLogData(parameters, response, executionTimeMs);

            // Convert to JSON
            String logMessage = objectMapper.writeValueAsString(searchLogData);

            // Log to CloudWatch
            logMessageToCloudWatch(logMessage);

            // Also save to Elasticsearch for analytics
            saveSearchLogToElasticsearch(searchLogData);

        } catch (Exception e) {
            log.error("Failed to log search activity", e);
        }
    }

    // Tạo dữ liệu log tìm kiếm
    private Map<String, Object> createSearchLogData(SearchRequestParameters parameters, SearchResponse response, long executionTimeMs) {
        Map<String, Object> logData = new HashMap<>();

        // Basic search info
        logData.put("searchQuery", parameters.getQuery());
        logData.put("page", parameters.getPage());
        logData.put("size", parameters.getSize());
        logData.put("totalResults", response.getPagination().getTotalElements());
        logData.put("executionTimeMs", executionTimeMs);
        logData.put("timestamp", LocalDateTime.now().toString());

        // Filters
        Map<String, Object> filters = new HashMap<>();
        if (parameters.getBrand() != null) filters.put("brand", parameters.getBrand());
        if (parameters.getCategory() != null) filters.put("category", parameters.getCategory());
        if (parameters.getMinPrice() != null) filters.put("minPrice", parameters.getMinPrice());
        if (parameters.getMaxPrice() != null) filters.put("maxPrice", parameters.getMaxPrice());
        logData.put("filters", filters);

        // User context
        String username = null;
        Long userId = null;
        boolean isAuthenticated = false;

        if (securityContextHelper.isAuthenticated()) {
            username = securityContextHelper.getCurrentUsername();
            logData.put("username", username);
            isAuthenticated = true;

            User user = userJpaRepository.findByUsername(username).orElse(null);
            if (user != null) {
                userId = user.getId();
                logData.put("userId", userId);
            }
        }

        logData.put("isAuthenticated", isAuthenticated);

        // Session ID from request context
        String sessionId = Optional.ofNullable(RequestContextHolder.getRequestAttributes())
                .map(attr -> (String) attr.getAttribute("sid", RequestAttributes.SCOPE_REQUEST))
                .orElse(null);
        logData.put("sessionId", sessionId);

        // User type for analytics
        String userType;
        if (isAuthenticated) {
            userType = "authenticated";
        } else {
            userType = sessionId != null ? "anonymous_with_session" : "anonymous_no_session";
        }
        logData.put("userType", userType);

        // Source info
        logData.put("source", "product-search");
        logData.put("logType", "search_activity");

        return logData;
    }

    // Lưu log tìm kiếm vào Elasticsearch để phục vụ phân tích
    private void saveSearchLogToElasticsearch(Map<String, Object> logData) {
        try {
            SearchLogCloudWatchDocument document = SearchLogCloudWatchDocument.builder()
                    .userId(logData.get("userId") != null ? Long.valueOf(logData.get("userId").toString()) : null)
                    .username((String) logData.get("username"))
                    .sessionId((String) logData.get("sessionId"))
                    .searchQuery((String) logData.get("searchQuery"))
                    .filters((Map<String, Object>) logData.get("filters"))
                    .page((Integer) logData.get("page"))
                    .size((Integer) logData.get("size"))
                    .totalResults(Long.valueOf(logData.get("totalResults").toString()))
                    .executionTimeMs(Long.valueOf(logData.get("executionTimeMs").toString()))
                    .timestamp(LocalDateTime.now())
                    .logGroup(logGroupName)
                    .logStream(logStreamName)
                    .source((String) logData.get("source"))
                    .isAuthenticated((Boolean) logData.get("isAuthenticated"))
                    .build();

            elasticsearchOperations.save(document);
            log.info("Search log saved to Elasticsearch for {} user with session: {}",
                    document.isAuthenticated()? "authenticated" : "anonymous",
                    document.getSessionId());

        } catch (Exception e) {
            log.error("Failed to save search log to Elasticsearch", e);
        }
    }

    // Đảm bảo log group tồn tại
    private void ensureLogGroupExists() {
        try {
            awsLogs.describeLogGroups(new DescribeLogGroupsRequest().withLogGroupNamePrefix(logGroupName));
        } catch (ResourceNotFoundException e) {
            awsLogs.createLogGroup(new CreateLogGroupRequest().withLogGroupName(logGroupName));
            log.info("Created CloudWatch log group: {}", logGroupName);
        }
    }

    // Đảm bảo log stream tồn tại
    private void ensureLogStreamExists() {
        try {
            awsLogs.describeLogStreams(new DescribeLogStreamsRequest()
                    .withLogGroupName(logGroupName)
                    .withLogStreamNamePrefix(logStreamName));
        } catch (ResourceNotFoundException e) {
            awsLogs.createLogStream(new CreateLogStreamRequest()
                    .withLogGroupName(logGroupName)
                    .withLogStreamName(logStreamName));
            log.info("Created CloudWatch log stream: {}", logStreamName);
        }
    }

    // Lấy sequence token cho log stream
    private String getSequenceToken() {
        try {
            DescribeLogStreamsResult result = awsLogs.describeLogStreams(
                    new DescribeLogStreamsRequest()
                            .withLogGroupName(logGroupName)
                            .withLogStreamNamePrefix(logStreamName));

            return result.getLogStreams().stream()
                    .filter(stream -> stream.getLogStreamName().equals(logStreamName))
                    .findFirst()
                    .map(LogStream::getUploadSequenceToken)
                    .orElse(null);
        } catch (Exception e) {
            log.warn("Failed to get sequence token", e);
            return null;
        }
    }
}

