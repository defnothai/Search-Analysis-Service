package com.g8.productelasticsearch.dto.response;

import lombok.AccessLevel;
import lombok.Builder;
import lombok.Data;
import lombok.experimental.FieldDefaults;

@Data
@Builder
@FieldDefaults(level = AccessLevel.PRIVATE)
public class TopTerm {
    String term;  // từ khóa tìm kiếm
    Long count;   // số lần xuất hiện trong khoảng thời gian đã query
}
