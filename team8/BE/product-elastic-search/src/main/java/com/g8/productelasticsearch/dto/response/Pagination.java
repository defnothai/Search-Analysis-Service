package com.g8.productelasticsearch.dto.response;

import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.experimental.FieldDefaults;

@Data
@FieldDefaults(level = AccessLevel.PRIVATE)
@AllArgsConstructor
public class Pagination {
    int page;
    int size;
    long totalElements;
    int totalPages;
}
