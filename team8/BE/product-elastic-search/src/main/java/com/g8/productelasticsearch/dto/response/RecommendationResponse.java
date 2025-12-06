package com.g8.productelasticsearch.dto.response;

import lombok.AccessLevel;
import lombok.Builder;
import lombok.Data;
import lombok.experimental.FieldDefaults;

import java.util.List;

@Builder
@Data
@FieldDefaults(level = AccessLevel.PRIVATE)
public class RecommendationResponse {
    List<RecommendationItem> byQuery;   // theo từ khóa hiện tại
    List<RecommendationItem> forUser;   // theo hành vi cá nhân (recent searches)
    List<RecommendationItem> forProduct;// tương tự 1 sản phẩm cụ thể (nếu có id)
}
