package com.g8.productelasticsearch.service;

import com.g8.productelasticsearch.document.SearchLogDocument;
import com.g8.productelasticsearch.repository.elastic.SearchLogElasticRepository;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;
import org.springframework.stereotype.Service;
import org.springframework.web.context.request.RequestAttributes;
import org.springframework.web.context.request.RequestContextHolder;

import java.time.Instant;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
@FieldDefaults(level = lombok.AccessLevel.PRIVATE, makeFinal = true)
public class SearchLogService {

    SearchLogElasticRepository repo;

    public void logSearch(Long userId, String sessionId, String searchTerm,
                          Map<String, Object> filters, Integer page, Integer size,
                          Long resultsCount, Long latencyMs) {
        try {
            log.info("Logging search to Elasticsearch for userId: {}", userId);

            // Get trace ID from request context
            String traceId = Optional.ofNullable(RequestContextHolder.getRequestAttributes())
                    .map(attr -> (String) attr.getAttribute("traceId", RequestAttributes.SCOPE_REQUEST))
                    .orElse(UUID.randomUUID().toString());

            SearchLogDocument searchLog = SearchLogDocument.builder()
                    .id(UUID.randomUUID().toString())
                    .timestamp(Instant.now())
                    .traceId(traceId)
                    .userId(userId)
                    .sessionId(sessionId)
                    .searchTerm(searchTerm)
                    .filters(filters)
                    .page(page)
                    .size(size)
                    .resultsCount(resultsCount)
                    .latencyMs(latencyMs)
                    .build();

            repo.save(searchLog);
            log.info("Search log saved to Elasticsearch with ID: {} for user: {}", searchLog.getId(), userId);
        } catch (Exception e) {
            log.error("Failed to save search log to Elasticsearch for user: {}", userId, e);
        }
    }
}
