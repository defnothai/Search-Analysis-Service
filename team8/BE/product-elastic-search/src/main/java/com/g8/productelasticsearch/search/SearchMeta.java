package com.g8.productelasticsearch.search;

import com.g8.productelasticsearch.search.query.QueryType;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;

import java.util.List;

@Getter
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class SearchMeta {
    List<String> fields;
    String index;
    QueryType type;
}
