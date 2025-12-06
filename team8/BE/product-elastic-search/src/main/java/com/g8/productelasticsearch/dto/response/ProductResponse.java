package com.g8.productelasticsearch.dto.response;

import lombok.*;
import lombok.experimental.FieldDefaults;

@EqualsAndHashCode(callSuper = true)
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
@FieldDefaults(level = AccessLevel.PRIVATE)
public class ProductResponse extends BaseResponse {
    String id;
    String name;
    String description;
    Double price;
    String categoryName;
    String brandName;
    String status;
    Boolean isApproved;
}
