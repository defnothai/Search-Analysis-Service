package com.g8.productelasticsearch.util;

import co.elastic.clients.elasticsearch._types.SortOrder;
import co.elastic.clients.elasticsearch._types.query_dsl.BoolQuery;
import co.elastic.clients.elasticsearch._types.query_dsl.Query;

import java.util.List;
import java.util.Objects;

import static com.g8.productelasticsearch.util.ElasticConstants.ProductFields.*;
import static com.g8.productelasticsearch.util.ElasticSearchUtil.*;


public class QueryRules {

    private static final String BOOST_FIELD_FORMAT = "%s^%f";

    private static String boostField(String field, float boost) {
        return BOOST_FIELD_FORMAT.formatted(field, boost);
    }

    private static final List<String> SEARCH_BOOST_FIELDS = List.of(
            boostField(NAME, 3.0f),
            boostField(CATEGORY_NAME, 1.5f),
            boostField(BRAND_NAME, 2.0f),
            boostField(DESCRIPTION, 5f)
    );

    public static QueryRule BRAND_QUERY = QueryRule.of(
            req -> Objects.nonNull(req.getBrand()),
            req -> buildTermQuery(BRAND_RAW, req.getBrand(), 5.0f)
    );

    public static QueryRule CATEGORY_QUERY = QueryRule.of(
            req -> Objects.nonNull(req.getCategory()),
            req -> buildTermQuery(CATEGORY_RAW, req.getCategory(), 5.0f)
    );

    public static QueryRule PRICE_QUERY = QueryRule.of(
            req -> Objects.nonNull(req.getMinPrice()) && Objects.nonNull(req.getMaxPrice()),
            req -> buildRangeQuery(PRICE, builder ->
                    builder.gte(req.getMinPrice()).lte(req.getMaxPrice()))
    );

    public static final QueryRule SEARCH_QUERY = QueryRule.of(
            srp -> Objects.nonNull(srp.getQuery()),
            srp -> buildMultiMatchQuery(SEARCH_BOOST_FIELDS, srp.getQuery())
    );

    public static boolean isAdmin(String role) {
        return role != null && ("ADMIN".equals(role) || role.contains("ADMIN"));
    }

    public static boolean isAnonymous(String role) {
        return role == null || "ANONYMOUS".equals(role);
    }

    public static boolean isRegularUser(String role) {
        return "USER".equals(role);
    }

    // Filter deleted products unless admin explicitly includes them
    public static final QueryRule EXCLUDE_DELETED_PRODUCTS = QueryRule.of(
            req -> !isAdmin(req.getCurrentUserRole()) || !Boolean.TRUE.equals(req.getIncludeDeleted()),
            req -> {
                // Build must_not query for deleted products
                BoolQuery boolQuery = BoolQuery.of(builder -> builder
                        .mustNot(ElasticSearchUtil.buildTermQuery("status", "DELETED", 1.0f))
                );
                return Query.of(q -> q.bool(boolQuery));
            }
    );


}
