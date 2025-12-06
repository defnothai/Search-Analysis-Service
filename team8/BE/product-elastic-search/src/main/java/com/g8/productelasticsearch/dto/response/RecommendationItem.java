package com.g8.productelasticsearch.dto.response;

import lombok.*;
import lombok.experimental.FieldDefaults;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
public class RecommendationItem {
    String id;
    String name;
    String brandName;
    String categoryName;
    Double price;
    String reason;
}
