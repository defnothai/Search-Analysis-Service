package com.g8.productelasticsearch.dto.response;

import lombok.AccessLevel;
import lombok.Builder;
import lombok.Data;
import lombok.experimental.FieldDefaults;

import java.util.List;

@Data
@Builder
@FieldDefaults(level = AccessLevel.PRIVATE)
public class TrendingSeries {
    String term; // từ khóa tìm kiếm
    List<TrendPoint> points; // chuỗi điểm theo thời gian
    private Double trendScore; // last / avg(previous)  (>=1 là đang tăng)
    private Double changePct;  // % thay đổi so với avg(previous)
    private Long   lastCount;  // đếm ở bucket cuối
    private Double prevAvg;    // trung bình các bucket trước
}
