package com.g8.productelasticsearch.dto.request;

import lombok.*;
import lombok.experimental.FieldDefaults;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
public class SearchRequestParameters {
    String query;       // từ khóa fuzzy search (name, description)
    String category;      // lọc theo category
    String brand;         // lọc theo brand
    Double minPrice;      // giá tối thiểu
    Double maxPrice;      // giá tối đa
    String sortField;     // trường sort (price, name, ...)
    String sortOrder;     // ASC | DESC
    Integer page;         // số trang
    Integer size;         // kích thước trang

    Boolean includeInactive;
    Boolean includeDeleted;
    String currentUserRole;
    String currentUsername;
    Long currentUserId;
}
