package com.g8.productelasticsearch.util;

import co.elastic.clients.elasticsearch._types.FieldValue;
import co.elastic.clients.elasticsearch._types.SortOptions;
import co.elastic.clients.elasticsearch._types.SortOrder;
import co.elastic.clients.elasticsearch._types.query_dsl.BoolQuery;
import co.elastic.clients.elasticsearch._types.query_dsl.Query;
import co.elastic.clients.elasticsearch.core.search.Suggester;
import com.g8.productelasticsearch.dto.request.SearchRequestParameters;
import com.g8.productelasticsearch.dto.request.SuggestionRequestParameters;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.elasticsearch.client.elc.NativeQuery;
import org.springframework.data.elasticsearch.core.query.FetchSourceFilter;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Slf4j
public class NativeQueryBuilder {

    private static final List<QueryRule> FILTER_QUERY_RULES = List.of(
            QueryRules.PRICE_QUERY,
            QueryRules.BRAND_QUERY,
            QueryRules.CATEGORY_QUERY
    );

    private static final List<QueryRule> MUST_QUERY_RULES = List.of(
            QueryRules.SEARCH_QUERY
    );

    private static final List<QueryRule> SHOULD_QUERY_RULES = List.of(
            QueryRules.BRAND_QUERY,
            QueryRules.CATEGORY_QUERY
    );

    // Role-based filter rules
    private static final List<QueryRule> ROLE_BASED_FILTER_RULES = List.of(
            QueryRules.EXCLUDE_DELETED_PRODUCTS
    );

//    public static NativeQuery toSearchQuery(SearchRequestParameters parameters) {
//        var filterQueries = buildQueries(FILTER_QUERY_RULES, parameters);
//        var mustQueries = buildQueries(MUST_QUERY_RULES, parameters);
//        var shouldQueries = buildQueries(SHOULD_QUERY_RULES, parameters);
//
//        var boolQuery = BoolQuery.of(builder -> builder
//                        .filter(filterQueries)
//                        .must(mustQueries)
//                //.should(shouldQueries)
//        );
//
//        var sortOptions = buildSort(parameters);
//
//        return NativeQuery.builder()
//                .withQuery(Query.of(builder -> builder.bool(boolQuery)))
//                .withPageable(PageRequest.of(parameters.getPage(), parameters.getSize()))
//                .withSort(sortOptions)
//                .withTrackTotalHits(true)
//                .build();
//    }

    public static NativeQuery toSearchQuery(SearchRequestParameters parameters) {
        if (parameters.getCurrentUserRole() == null) {
            parameters.setCurrentUserRole("ANONYMOUS");
        }
        // Build different types of queries
        var filterQueries = buildQueries(FILTER_QUERY_RULES, parameters);
        var mustQueries = buildQueries(MUST_QUERY_RULES, parameters);
        var roleBasedFilters = buildQueries(ROLE_BASED_FILTER_RULES, parameters);

        // Combine basic filter queries
        var allFilterQueries = new ArrayList<Query>();
        allFilterQueries.addAll(filterQueries);
        allFilterQueries.addAll(roleBasedFilters);

        // Build the main bool query based on user role
        BoolQuery.Builder mainQueryBuilder = new BoolQuery.Builder();

        // Add must queries (search terms)
        if (!mustQueries.isEmpty()) {
            mainQueryBuilder.must(mustQueries);
        }

        // Add basic filters
        if (!allFilterQueries.isEmpty()) {
            mainQueryBuilder.filter(allFilterQueries);
        }

        // Role-based logic
        if (QueryRules.isAdmin(parameters.getCurrentUserRole())) {
            handleAdminRoleFiltering(mainQueryBuilder, parameters);
        } else if (QueryRules.isRegularUser(parameters.getCurrentUserRole())) {
            handleUserRoleFiltering(mainQueryBuilder, parameters);
        } else {
            handleAnonymousRoleFiltering(mainQueryBuilder, parameters);
        }

        var boolQuery = mainQueryBuilder.build();
        var sortOptions = buildSort(parameters);

        return NativeQuery.builder()
                .withQuery(Query.of(builder -> builder.bool(boolQuery)))
                .withPageable(PageRequest.of(parameters.getPage(), parameters.getSize()))
                .withSort(sortOptions)
                .withTrackTotalHits(true)
                .build();
    }

    private static void handleAdminRoleFiltering(BoolQuery.Builder queryBuilder, SearchRequestParameters parameters) {
        // Admin can control what they want to see via parameters
        if (!Boolean.TRUE.equals(parameters.getIncludeInactive())) {
            queryBuilder.filter(ElasticSearchUtil.buildTermQuery("status", "ACTIVE", 1.0f));
        }
    }

    private static void handleUserRoleFiltering(BoolQuery.Builder queryBuilder, SearchRequestParameters parameters) {
        // Regular users see: (approved AND active) OR (their own products)
        List<Query> shouldQueries = new ArrayList<>();

        // Public products (approved and active)
        BoolQuery publicProductsQuery = BoolQuery.of(builder -> builder
                .filter(ElasticSearchUtil.buildTermQuery("isApproved", true, 1.0f))
                .filter(ElasticSearchUtil.buildTermQuery("status", "ACTIVE", 1.0f))
        );
        shouldQueries.add(Query.of(q -> q.bool(publicProductsQuery)));

        // User's own products (if userId is available)
        if (parameters.getCurrentUserId() != null) {
            Query userOwnProductsQuery = ElasticSearchUtil.buildTermQuery("createdBy", parameters.getCurrentUserId(), 2.0f);
            shouldQueries.add(userOwnProductsQuery);
        }

        queryBuilder.should(shouldQueries);
        queryBuilder.minimumShouldMatch("1"); // At least one should clause must match
    }

    private static void handleAnonymousRoleFiltering(BoolQuery.Builder queryBuilder, SearchRequestParameters parameters) {
        // Anonymous users see only approved and active products
        queryBuilder.filter(ElasticSearchUtil.buildTermQuery("isApproved", true, 1.0f));
        queryBuilder.filter(ElasticSearchUtil.buildTermQuery("status", "ACTIVE", 1.0f));
    }


    private static List<Query> buildQueries(List<QueryRule> queryRules, SearchRequestParameters parameters) {
        return queryRules.stream()
                .map(qr -> qr.build(parameters))
                .flatMap(Optional::stream)
                .toList();
    }

    private static String normalizeSortField(String sortField) {
        if (sortField == null) return null;
        return switch (sortField) {
            case "name" -> ElasticConstants.ProductFields.NAME_RAW;
            case "price" -> ElasticConstants.ProductFields.PRICE_RAW;
            default -> sortField;
        };
    }

    private static List<SortOptions> buildSort(SearchRequestParameters parameters) {
        boolean hasQuery = StringUtils.hasText(parameters.getQuery());
        List<SortOptions> sortOptions = new ArrayList<>();
        if (hasQuery) {
            sortOptions.add(SortOptions.of(s -> s.score(sc -> sc.order(SortOrder.Desc))));
        }
        String field = normalizeSortField(parameters.getSortField());
        if (field != null && parameters.getSortOrder() != null) {
            SortOrder order = parameters.getSortOrder()
                    .equalsIgnoreCase("ASC")
                    ? SortOrder.Asc
                    : SortOrder.Desc;

            sortOptions.add(SortOptions.of(s -> s.field(f -> f
                    .field(field)
                    .order(order)
            )));
        }

        return sortOptions;
    }

    public static NativeQuery toSuggestQuery(SuggestionRequestParameters parameters) {
        Suggester suggester = ElasticSearchUtil.buildCompletionSuggester(
                ElasticConstants.Suggestion.SUGGEST_NAME,
                ElasticConstants.Suggestion.SEARCH_TERM,
                parameters.getPrefix(),
                parameters.getLimit()
        );
        return NativeQuery.builder()
                .withSuggester(suggester)
                .withMaxResults(0)
                .withSourceFilter(FetchSourceFilter.of(b -> b.withExcludes("*")))
                .build();
    }

}
