/*
 * @ {#} CloudWatchToElasticSyncService.java   1.0     10/4/2025
 *
 * Copyright (c) 2025 IUH. All rights reserved.
 */

package com.g8.productelasticsearch.service;

import com.amazonaws.services.logs.AWSLogs;
import com.amazonaws.services.logs.model.FilterLogEventsRequest;
import com.amazonaws.services.logs.model.FilterLogEventsResult;
import com.amazonaws.services.logs.model.FilteredLogEvent;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.g8.productelasticsearch.document.SearchLogCloudWatchDocument;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.elasticsearch.core.ElasticsearchOperations;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.HashMap;
import java.util.Map;

/*
 * @description:
 * @author: Nguyen Tan Thai Duong
 * @date:   10/4/2025
 * @version:    1.0
 */
@Service
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
@Slf4j
public class CloudWatchToElasticSyncService {
    final AWSLogs awsLogs;
    final ElasticsearchOperations elasticsearchOperations;
    final ObjectMapper objectMapper;

    @Value("${aws.cloudwatch.log-group}")
    String logGroupName;

    @Value("${aws.cloudwatch.sync.enabled:true}")
    boolean syncEnabled;

    @Value("${aws.cloudwatch.sync.interval-hours:1}")
    int syncIntervalHours;

    // Chạy mỗi giờ để đồng bộ log từ CloudWatch về Elasticsearch
    @Scheduled(fixedRateString = "${aws.cloudwatch.sync.interval-ms:3600000}") // 1 hour default
    public void syncCloudWatchLogsToElasticsearch() {
        if (!syncEnabled) {
            log.debug("CloudWatch to Elasticsearch sync is disabled");
            return;
        }

        try {
            log.info("Starting CloudWatch to Elasticsearch sync");

            // Calculate time range for sync (last hour)
            long endTime = System.currentTimeMillis();
            long startTime = endTime - (syncIntervalHours * 60 * 60 * 1000); // last N hours

            syncLogsFromTimeRange(startTime, endTime);

            log.info("Completed CloudWatch to Elasticsearch sync");

        } catch (Exception e) {
            log.error("Failed to sync CloudWatch logs to Elasticsearch", e);
        }
    }

    public void syncLogsFromTimeRange(long startTime, long endTime) {
        try {
            FilterLogEventsRequest request = new FilterLogEventsRequest()
                    .withLogGroupName(logGroupName)
                    .withStartTime(startTime)
                    .withEndTime(endTime)
                    .withFilterPattern("{ $.logType = \"search_activity\" }"); // Filter only search activity logs

            String nextToken = null;
            int processedCount = 0;

            do {
                if (nextToken != null) {
                    request.setNextToken(nextToken);
                }

                FilterLogEventsResult result = awsLogs.filterLogEvents(request);

                for (FilteredLogEvent event : result.getEvents()) {
                    try {
                        processLogEvent(event);
                        processedCount++;
                    } catch (Exception e) {
                        log.error("Failed to process log event: {}", event.getMessage(), e);
                    }
                }

                nextToken = result.getNextToken();

            } while (nextToken != null);

            log.info("Processed {} log events from CloudWatch", processedCount);

        } catch (Exception e) {
            log.error("Failed to fetch logs from CloudWatch", e);
        }
    }

    private void processLogEvent(FilteredLogEvent event) throws Exception {
        try {
            // Parse log message as JSON
            JsonNode logNode = objectMapper.readTree(event.getMessage());

            // Create SearchLogCloudWatchDocument
            SearchLogCloudWatchDocument document = SearchLogCloudWatchDocument.builder()
                    .id(generateLogId(event))
                    .userId(logNode.has("userId") ? logNode.get("userId").asLong() : null)
                    .username(logNode.has("username") ? logNode.get("username").asText() : null)
//                    .sessionId(logNode.has("sessionId") ? logNode.get("sessionId").asText() : null)
                    .searchQuery(logNode.has("searchQuery") ? logNode.get("searchQuery").asText() : null)
                    .filters(parseFilters(logNode.get("filters")))
                    .page(logNode.has("page") ? logNode.get("page").asInt() : null)
                    .size(logNode.has("size") ? logNode.get("size").asInt() : null)
                    .totalResults(logNode.has("totalResults") ? logNode.get("totalResults").asLong() : null)
                    .executionTimeMs(logNode.has("executionTimeMs") ? logNode.get("executionTimeMs").asLong() : null)
                    .timestamp(LocalDateTime.ofInstant(
                            Instant.ofEpochMilli(event.getTimestamp()),
                            ZoneId.systemDefault()))
                    .logGroup(logGroupName)
                    .logStream(event.getLogStreamName())
                    .source("cloudwatch-sync")
                    .build();

            // Save to Elasticsearch
            elasticsearchOperations.save(document);

        } catch (Exception e) {
            log.error("Failed to process CloudWatch log event", e);
            throw e;
        }
    }

    private String generateLogId(FilteredLogEvent event) {
        return String.format("%s-%d-%s",
                event.getLogStreamName(),
                event.getTimestamp(),
                event.getEventId());
    }

    private Map<String, Object> parseFilters(JsonNode filtersNode) {
        Map<String, Object> filters = new HashMap<>();
        if (filtersNode != null && filtersNode.isObject()) {
            filtersNode.fields().forEachRemaining(entry -> {
                filters.put(entry.getKey(), entry.getValue().asText());
            });
        }
        return filters;
    }

    // Manual sync method for immediate synchronization
    public void performManualSync(int lastHours) {
        log.info("Performing manual CloudWatch sync for last {} hours", lastHours);

        long endTime = System.currentTimeMillis();
        long startTime = endTime - (lastHours * 60 * 60 * 1000);

        syncLogsFromTimeRange(startTime, endTime);
    }
}

