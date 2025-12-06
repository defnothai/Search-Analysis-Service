package com.g8.productelasticsearch.util;

import co.elastic.clients.elasticsearch._types.query_dsl.Query;
import com.g8.productelasticsearch.dto.request.SearchRequestParameters;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.NoArgsConstructor;
import lombok.experimental.FieldDefaults;

import java.util.Optional;
import java.util.function.Function;
import java.util.function.Predicate;

@NoArgsConstructor
@AllArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
public class QueryRule {
    Predicate<SearchRequestParameters> predicate;
    Function<SearchRequestParameters, Query> function;

    public static QueryRule of(Predicate<SearchRequestParameters> predicate,
                               Function<SearchRequestParameters, Query> function) {
        return new QueryRule(predicate, function);
    }

    public Optional<Query> build(SearchRequestParameters parameters) {
        return Optional.ofNullable(parameters)
                .filter(predicate)
                .map(function);
    }

}
