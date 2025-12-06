package com.g8.productelasticsearch.service;

import co.elastic.clients.elasticsearch._types.aggregations.*;
import co.elastic.clients.elasticsearch._types.query_dsl.*;
import com.g8.productelasticsearch.dto.request.SearchRequestParameters;
import com.g8.productelasticsearch.dto.response.*;
import com.g8.productelasticsearch.entities.User;
import com.g8.productelasticsearch.enums.ProductStatus;
import com.g8.productelasticsearch.repository.jpa.UserJpaRepository;
import com.g8.productelasticsearch.util.ElasticConstants;
import com.g8.productelasticsearch.util.ElasticSearchUtil;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.data.elasticsearch.client.elc.ElasticsearchAggregation;
import org.springframework.data.elasticsearch.client.elc.ElasticsearchAggregations;
import org.springframework.data.elasticsearch.client.elc.NativeQuery;
import org.springframework.data.elasticsearch.core.ElasticsearchOperations;
import org.springframework.data.elasticsearch.core.SearchHits;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.web.context.request.RequestAttributes;
import org.springframework.web.context.request.RequestContextHolder;

import java.time.Instant;
import java.util.*;
import java.util.stream.Collectors;

@RequiredArgsConstructor
@Service
@FieldDefaults(level = lombok.AccessLevel.PRIVATE, makeFinal = true)
public class SearchAnalyticsService {

    ElasticsearchOperations elasticsearchOperations;
    private final UserJpaRepository userJpaRepository;
    private final ProductService productService;

    private Query buildTimestampRange(Instant from, Instant to) {
        final Instant finalTo = to == null ? Instant.now() : to;
        final Instant finalFrom = from == null ? Instant.now().minusSeconds(7 * 24 * 3600) : from;
        return ElasticSearchUtil.buildTimeRangeQuery(
                "timestamp",
                builder -> builder
                        .gte(finalFrom.toString())
                        .lte(finalTo.toString())
        );
    }

    // ======= 1) Top N từ khoá trong khoảng thời gian (có thể chỉ tính các lượt có kết quả) =======
    public List<TopTerm> topTerms(Instant from, Instant to, int size, boolean onlyWithResults) {
        // a) Query thời gian
        Query timestampRange = buildTimestampRange(from, to);
        Query mainQuery;
        // b) Nếu onlyWithResults = true, filter thêm resultsCount > 0
        if (onlyWithResults) {
            NumberRangeQuery numberRangeQuery = new NumberRangeQuery.Builder()
                                                    .field("resultsCount")
                                                    .gt(0.0)
                                                    .build();
            RangeQuery resultCountQuery = RangeQuery.of(
                    builder -> builder.number(numberRangeQuery)
            );
            BoolQuery boolQuery = new BoolQuery.Builder()
                                    .must(timestampRange)
                                    .filter(resultCountQuery)
                                    .build();
            mainQuery = Query.of(builder -> builder.bool(boolQuery));
        } else {
            mainQuery = timestampRange;
        }

        // c) Tạo NativeQuery với aggregation terms trên field "searchTerm"
        TermsAggregation termsAggregation = TermsAggregation.of(
                builder -> builder.field("searchTerm.raw")
                                        .size(size)
        );
        Aggregation topTerms = Aggregation.of(builder -> builder.terms(termsAggregation));
        NativeQuery nativeQueryWithAgg = NativeQuery.builder()
                .withQuery(mainQuery)
                .withMaxResults(0)
                .withTrackTotalHits(true)
                .withAggregation("top_terms", topTerms)
                .build();

        SearchHits<Map> hits = elasticsearchOperations.search(
                nativeQueryWithAgg,
                Map.class,
                ElasticConstants.Index.USER_SEARCH_LOGS
        );
        List<TopTerm> out = new ArrayList<>();

        if (hits.hasAggregations()) {
            ElasticsearchAggregations aggregations = (ElasticsearchAggregations) hits.getAggregations();
            ElasticsearchAggregation esAgg = aggregations.get("top_terms");
            if (esAgg != null) {
                Aggregate agg = esAgg.aggregation().getAggregate(); // Lấy Aggregate gốc từ ElasticsearchAggregation
                if (agg.isSterms()) {
                    for (StringTermsBucket bucket : agg.sterms().buckets().array()) {
                        out.add(TopTerm.builder()
                                .term(bucket.key().stringValue())
                                .count(bucket.docCount())
                                .build());
                    }
                }
            }
        }


        return out;
    }

    /** Trending: lấy topK terms & đếm theo date_histogram (fixedInterval: "1h", "1d", ...) */
    public List<TrendingSeries> trendingTopK(Instant from, Instant to, int topK, String fixedInterval) {
        // 1) Base query theo timestamp
        Query base = buildTimestampRange(from, to);

        // 2) Aggregation con: date_histogram
        DateHistogramAggregation dateHistogramAggregation = DateHistogramAggregation.of(
                b -> b.field("timestamp")
                        .fixedInterval(fi -> fi.time(fixedInterval))
        );
        Aggregation overTime = new Aggregation.Builder()
                .dateHistogram(dateHistogramAggregation)
                .build();

        // 3) Aggregation cha: terms topK searchTerm
        Aggregation top = new Aggregation.Builder()
                .terms(t -> t.field("searchTerm.raw").size(topK))
                .aggregations(Map.of("over_time", overTime))
                .build();

        NativeQuery nq = NativeQuery.builder()
                .withQuery(base)
                .withMaxResults(0)
                .withAggregation("top_terms", top)
                .build();

        SearchHits<Map> hits = elasticsearchOperations.search(
                nq, Map.class, ElasticConstants.Index.USER_SEARCH_LOGS
        );

        List<TrendingSeries> series = new ArrayList<>();

        if (hits.hasAggregations()) {
            // 4) Lấy aggregations wrapper
            ElasticsearchAggregations aggregations = (ElasticsearchAggregations) hits.getAggregations();

            // 5) Lấy agg "top_terms"
            ElasticsearchAggregation esAgg = aggregations.get("top_terms");
            if (esAgg != null) {
                Aggregate topAgg = esAgg.aggregation().getAggregate();

                if (topAgg.isSterms()) {
                    for (StringTermsBucket tb : topAgg.sterms().buckets().array()) {
                        String term = tb.key().stringValue();
                        List<TrendPoint> points = new ArrayList<>();

                        // 6) Lấy sub-aggregation "over_time"
                        Aggregate sub = tb.aggregations().get("over_time");
                        if (sub != null && sub.isDateHistogram()) {
                            for (DateHistogramBucket hb : sub.dateHistogram().buckets().array()) {
                                points.add(TrendPoint.builder()
                                        .timestamp(hb.key())
                                        .count(hb.docCount())
                                        .build());
                            }
                        }

                        series.add(
                                TrendingSeries.builder()
                                        .term(term)
                                        .points(points)
                                        .build()
                        );
                    }
                }
            }
        }

        // TÍNH trend cho từng series và sắp xếp lại theo 'độ nóng'
        for (TrendingSeries s : series) {
            TrendMetrics m = TrendMetrics.computeTrendMetrics(s.getPoints());
            s.setTrendScore(m.getTrendScore());
            s.setChangePct(m.getChangePct());
            s.setLastCount(m.getLastCount());
            s.setPrevAvg(m.getPrevAvg());
        }

        // Sort DESC theo trendScore (term “đang lên” nổi lên trước)
        series.sort((a, b) -> {
            double sa = (a.getTrendScore() != null) ? a.getTrendScore() : 0d;
            double sb = (b.getTrendScore() != null) ? b.getTrendScore() : 0d;
            return Double.compare(sb, sa); // desc
        });


        return series;
    }

    /** Top N zero-result terms (resultsCount == 0) trong [from, to] */
    public List<TopTerm> zeroResultTopTerms(Instant from, Instant to, int size) {
        // 1) Query filter resultsCount == 0
        NumberRangeQuery numberRangeQuery = new NumberRangeQuery.Builder()
                .field("resultsCount")
                .gte(0.0)
                .lte(0.0)
                .build();
        RangeQuery resultCountQuery = RangeQuery.of(b -> b.number(numberRangeQuery));

        // bool must(timestampRange) + filter(resultsCount == 0)
        BoolQuery boolQuery = new BoolQuery.Builder()
                .must(buildTimestampRange(from, to))
                .filter(resultCountQuery)
                .build();
        Query query = Query.of(b -> b.bool(boolQuery));

        // 2) Aggregation terms searchTerm.raw
        Aggregation bad = new Aggregation.Builder()
                .terms(t -> t.field("searchTerm.raw").size(size))
                .build();

        NativeQuery nq = NativeQuery.builder()
                .withQuery(query)
                .withAggregation("bad_terms", bad)
                .withMaxResults(0)
                .build();

        SearchHits<Map> hits = elasticsearchOperations.search(
                nq, Map.class, ElasticConstants.Index.USER_SEARCH_LOGS
        );

        List<TopTerm> out = new ArrayList<>();

        // 3) Lấy aggregation từ wrapper
        if (hits.hasAggregations()) {
            ElasticsearchAggregations aggregations = (ElasticsearchAggregations) hits.getAggregations();
            ElasticsearchAggregation esAgg = aggregations.get("bad_terms");
            if (esAgg != null) {
                Aggregate agg = esAgg.aggregation().getAggregate();
                if (agg.isSterms()) {
                    for (StringTermsBucket b : agg.sterms().buckets().array()) {
                        out.add(TopTerm.builder()
                                .term(b.key().stringValue())
                                .count(b.docCount())
                                .build());
                    }
                }
            }
        }

        return out;
    }

    /** Recent searches theo userId hoặc sessionId; sort timestamp desc, lấy N gần nhất */
    public List<String> recentSearches(int limit) {
        String sessionId = Optional.ofNullable(
                (String) RequestContextHolder.getRequestAttributes()
                        .getAttribute("sid", RequestAttributes.SCOPE_REQUEST)
        ).orElse(null);

        User user = null;
        String username = SecurityContextHolder.getContext().getAuthentication().getName();
        Long userId;
        if (username != "anonymousUser") {
            user = userJpaRepository.findByUsername(username).get();
            userId = user.getId();
        } else {
            userId = null;
        }
        if (userId == null && sessionId == null) return List.of();

        Query q = Query.of(b -> b.bool(bb -> {
            // must: searchTerm exists
            bb.must(m -> m.exists(e -> e.field("searchTerm")));
            // filter: userId hoặc sessionId
            if (userId != null) {
                bb.filter(f -> f.term(t -> t.field("userId").value(userId)));
            } else {
                bb.filter(f -> f.term(t -> t.field("sessionId").value(sessionId)));
            }
            return bb;
        }));

        NativeQuery nq = NativeQuery.builder()
                .withQuery(q)
                .withSort(s -> s.field(f -> f.field("timestamp")
                        .order(co.elastic.clients.elasticsearch._types.SortOrder.Desc)))
                .withMaxResults(limit)
                .build();

        SearchHits<Map> hits = elasticsearchOperations.search(nq, Map.class, ElasticConstants.Index.USER_SEARCH_LOGS);

        List<String> terms = new ArrayList<>();
        hits.forEach(h -> {
            Object st = h.getContent().get("searchTerm");
            if (st instanceof String s && !s.isBlank()) terms.add(s);
        });
        List<String> dedup = new ArrayList<>();
        for (String t : terms) {
            if (!dedup.contains(t)) dedup.add(t);
        }
        return dedup;
    }


    public List<ProductResponse> recommend(SearchRequestParameters parameters, Long productId) {
        // 1) Lấy seed và chuyển sang danh sách mutable
        List<ProductResponse> seed = productService.search(parameters, false).getResults();
        Map<String, ProductResponse> dedup = new LinkedHashMap<>();
        for (ProductResponse p : seed) {
            if (!Objects.equals(p.getId(), productId)) {
                dedup.put(p.getId(), p);
            }
        }

        // 2) Bổ sung theo recent searches
        for (String recent : recentSearches(10)) {
            SearchRequestParameters params = SearchRequestParameters.builder()
                    .query(recent)
                    .size(8)
                    .page(0)
                    .build();
            List<ProductResponse> more = productService.search(params, false).getResults();
            for (ProductResponse p : more) {
                if (!Objects.equals(p.getId(), productId)) {
                    dedup.putIfAbsent(p.getId(), p);
                }
            }
        }
        // filter những sản phầm đã được duyệt
        ArrayList<ProductResponse> out = new ArrayList<>(dedup.values());
        out = out.stream()
                .filter(productResponse ->
                        Boolean.TRUE.equals(productResponse.getIsApproved()) &&
                                Objects.equals(productResponse.getStatus(), ProductStatus.ACTIVE.name()))
                .collect(Collectors.toCollection(ArrayList::new));
        return out;
    }

}

