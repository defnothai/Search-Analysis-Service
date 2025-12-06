package com.g8.productelasticsearch.dto.response;

import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.experimental.FieldDefaults;

import java.util.List;

@Data
@FieldDefaults(level = AccessLevel.PRIVATE)
@AllArgsConstructor
public class SearchResponse {
    List<ProductResponse> results;
    Pagination pagination;
    long timeTaken;
}
