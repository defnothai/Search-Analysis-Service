package com.g8.productelasticsearch.dto.response;

import lombok.AccessLevel;
import lombok.Builder;
import lombok.Data;
import lombok.experimental.FieldDefaults;

@Data
@FieldDefaults(level = AccessLevel.PRIVATE)
@Builder
public class TrendPoint {
    Long timestamp; // mốc thời gian (epoch millis)
    Long count;     // số lần xuất hiện trong khoảng thời gian này
}
