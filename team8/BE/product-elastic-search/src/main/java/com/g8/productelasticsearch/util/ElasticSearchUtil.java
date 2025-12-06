package com.g8.productelasticsearch.util;

import co.elastic.clients.elasticsearch._types.FieldSort;
import co.elastic.clients.elasticsearch._types.SortOptions;
import co.elastic.clients.elasticsearch._types.SortOrder;
import co.elastic.clients.elasticsearch._types.aggregations.Aggregation;
import co.elastic.clients.elasticsearch._types.aggregations.TermsAggregation;
import co.elastic.clients.elasticsearch._types.query_dsl.*;
import co.elastic.clients.elasticsearch.core.search.CompletionSuggester;
import co.elastic.clients.elasticsearch.core.search.FieldSuggester;
import co.elastic.clients.elasticsearch.core.search.SuggestFuzziness;
import co.elastic.clients.elasticsearch.core.search.Suggester;

import java.util.List;
import java.util.function.Function;
import java.util.function.UnaryOperator;
import java.util.stream.Collectors;

public class ElasticSearchUtil {
    public static Suggester buildCompletionSuggester(String suggestName, String field,
                                                     String prefix, int limit) {
        SuggestFuzziness suggestFuzziness = SuggestFuzziness.of(builder ->
                builder.fuzziness(ElasticConstants.Fuzzy.LEVEL)
                        .prefixLength(ElasticConstants.Fuzzy.PREFIX_LENGTH)
                        .unicodeAware(true)
        );
        CompletionSuggester completionSuggester = CompletionSuggester.of(builder ->
                builder.field(field)
                        .size(limit)
                        .fuzzy(suggestFuzziness)
                        .skipDuplicates(true)
        );
        FieldSuggester fieldSuggester = FieldSuggester.of(builder ->
                builder.prefix(prefix)
                        .completion(completionSuggester)
        );
        return Suggester.of(builder ->
                builder.suggesters(suggestName, fieldSuggester)
        );
    }

    public static Query buildTermQuery(String field, String value, float boost) {
        TermQuery termQuery = TermQuery.of(builder -> builder.field(field)
                .value(value)
                .boost(boost)
                .caseInsensitive(true)
        );
        return Query.of(builder -> builder.term(termQuery));
    }

    // Build term query with long value
    public static Query buildTermQuery(String field, Long value, float boost) {
        TermQuery termQuery = TermQuery.of(builder -> builder
                .field(field)
                .value(value)
                .boost(boost)
        );
        return Query.of(builder -> builder.term(termQuery));
    }

    // Build term query with boolean value
    public static Query buildTermQuery(String field, Boolean value, float boost) {
        TermQuery termQuery = TermQuery.of(builder -> builder
                .field(field)
                .value(value)
                .boost(boost)
        );
        return Query.of(builder -> builder.term(termQuery));
    }

    // Build match all query
    public static Query buildMatchAllQuery() {
        return Query.of(builder -> builder.matchAll(MatchAllQuery.of(m -> m)));
    }

    public static Query buildRangeQuery(String field, UnaryOperator<NumberRangeQuery.Builder> function) {
        NumberRangeQuery numberRangeQuery = NumberRangeQuery.of(
                builder ->
                function.apply(builder.field(field))
        );
        RangeQuery rangeQuery = RangeQuery.of(builder -> builder.number(numberRangeQuery));
        return Query.of(builder -> builder.range(rangeQuery));
    }

    public static Query buildTimeRangeQuery(String field, UnaryOperator<DateRangeQuery.Builder> function) {
        DateRangeQuery dateRangeQuery = DateRangeQuery.of(
                builder ->
                function.apply(builder.field(field))
        );
        RangeQuery rangeQuery = RangeQuery.of(builder -> builder.date(dateRangeQuery));
        return Query.of(builder -> builder.range(rangeQuery));
    }


    public static Query buildMultiMatchQuery(List<String> fields, String searchTerm) {
        MultiMatchQuery mmq = MultiMatchQuery.of(b -> b
                .query(searchTerm)
                .fields(fields)
                .fuzziness(ElasticConstants.Fuzzy.LEVEL)
                .prefixLength(ElasticConstants.Fuzzy.PREFIX_LENGTH)
                .operator(Operator.Or)
                .type(TextQueryType.BestFields)
        );
        Query mm = Query.of(b -> b.multiMatch(mmq));

        List<String> phraseFields = fields.stream()
                .filter(f -> !f.endsWith(".raw"))
                .collect(Collectors.toList());

        MultiMatchQuery phraseMM = MultiMatchQuery.of(b -> b
                .query(searchTerm)
                .fields(phraseFields)
                .type(TextQueryType.Phrase)
                .slop(1)
                .boost(3.0f)
        );
        Query phrase = Query.of(b -> b.multiMatch(phraseMM));

        BoolQuery bool = BoolQuery.of(b -> b
                .must(mm)
                .should(phrase)
        );
        return Query.of(b -> b.bool(bool));
    }


//    public static Query buildMultiMatchQuery(List<String> fields, String searchTerm) {
//        MultiMatchQuery multiMatchQuery = MultiMatchQuery.of(builder ->
//                builder.query(searchTerm)
//                        .fields(fields)
//                        .fuzziness(ElasticConstants.Fuzzy.LEVEL)
//                        .prefixLength(ElasticConstants.Fuzzy.PREFIX_LENGTH)
//                        .operator(Operator.Or)
//                        .type(TextQueryType.BestFields)
//        );
//        return Query.of(builder -> builder.multiMatch(multiMatchQuery));
//    }

    public static SortOptions buildSort(String field, SortOrder order) {
        FieldSort fieldSort = FieldSort.of(builder -> builder
                .field(field)
                .order(order)
        );
        return SortOptions.of(builder -> builder.field(fieldSort));
    }

    public static Aggregation buildTermsAggregation(String field) {
        TermsAggregation termsAggregation = TermsAggregation.of(builder ->
                builder.field(field)
                        .size(10)
        );
        return Aggregation.of(builder -> builder.terms(termsAggregation));
    }

}
