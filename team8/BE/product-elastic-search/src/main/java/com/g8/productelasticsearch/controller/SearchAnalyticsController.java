package com.g8.productelasticsearch.controller;

import com.g8.productelasticsearch.dto.request.RecommendRequest;
import com.g8.productelasticsearch.dto.response.ProductResponse;
import com.g8.productelasticsearch.dto.response.TopTerm;
import com.g8.productelasticsearch.dto.response.TrendingSeries;
import com.g8.productelasticsearch.service.SearchAnalyticsService;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;
import java.time.Instant;
import java.util.List;

@RestController
@RequestMapping("/api/analytics/search")
@RequiredArgsConstructor
@FieldDefaults(level = lombok.AccessLevel.PRIVATE, makeFinal = true)
public class SearchAnalyticsController {

    SearchAnalyticsService service;

    @GetMapping("/top-terms")
    public List<TopTerm> topTerms(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant from,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant to,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "true") boolean onlyWithResults
    ) {
        return service.topTerms(from, to, size, onlyWithResults);
    }

    @GetMapping("/trending")
    public List<TrendingSeries> trending(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant from,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant to,
            @RequestParam(defaultValue = "5") int topK,
            @RequestParam(defaultValue = "1h") String interval
    ) {
        return service.trendingTopK(from, to, topK, interval);
    }

    @GetMapping("/zero-terms")
    public List<TopTerm> zeroTerms(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant from,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant to,
            @RequestParam(defaultValue = "20") int size
    ) {
        return service.zeroResultTopTerms(from, to, size);
    }

    @GetMapping("/recent-searches")
    public List<String> recentSearches(
            @RequestParam(defaultValue = "20") int limit
    ) {
        return service.recentSearches(limit);
    }

    @PostMapping("/recommendations")
    public List<ProductResponse> multiSearch(@RequestBody RecommendRequest request) throws IOException {
        return service.recommend(request.getSearchRequests(), request.getProductId());
    }


}
