package com.g8.productelasticsearch.dto.request;

import lombok.AccessLevel;
import lombok.Data;
import lombok.experimental.FieldDefaults;

@Data
@FieldDefaults(level = AccessLevel.PRIVATE)
public class RecommendRequest {
    SearchRequestParameters searchRequests;
    Long productId;
}
