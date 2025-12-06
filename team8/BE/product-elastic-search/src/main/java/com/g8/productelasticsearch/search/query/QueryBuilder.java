package com.g8.productelasticsearch.search.query;

import co.elastic.clients.elasticsearch._types.query_dsl.MatchQuery;
import co.elastic.clients.elasticsearch._types.query_dsl.MultiMatchQuery;
import co.elastic.clients.elasticsearch._types.query_dsl.Query;
import co.elastic.clients.elasticsearch.core.SearchRequest;
import com.g8.productelasticsearch.search.SearchFilters;
import com.g8.productelasticsearch.search.SearchMeta;

public final class QueryBuilder {
    public static SearchRequest buildSearchRequest(SearchFilters filters, SearchMeta meta) {
        SearchRequest.Builder builder = new SearchRequest.Builder();
        builder.index(meta.getIndex());

        Query.Builder queryBuilder = new Query.Builder();

        if (meta.getType() == QueryType.MATCH) {
            if (meta.getFields().size() == 1) {
                // Nếu chỉ có 1 trường, dùng match
                MatchQuery.Builder matchQueryBuilder = new MatchQuery.Builder();
                matchQueryBuilder.field(meta.getFields().get(0));
                matchQueryBuilder.query(filters.getTerm());
                queryBuilder.match(matchQueryBuilder.build());
            } else {
                // Nếu nhiều trường, dùng multi_match
                MultiMatchQuery.Builder multiMatchQueryBuilder = new MultiMatchQuery.Builder();
                multiMatchQueryBuilder.fields(meta.getFields());
                multiMatchQueryBuilder.query(filters.getTerm());
                queryBuilder.multiMatch(multiMatchQueryBuilder.build());
            }
        }
        builder.query(queryBuilder.build());

        return builder.build();
    }
}
