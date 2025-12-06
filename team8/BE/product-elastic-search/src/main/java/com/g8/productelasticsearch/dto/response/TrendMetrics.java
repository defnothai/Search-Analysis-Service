package com.g8.productelasticsearch.dto.response;

import lombok.AccessLevel;
import lombok.Builder;
import lombok.Data;
import lombok.experimental.FieldDefaults;

import java.util.List;

@Builder
@Data
@FieldDefaults(level = AccessLevel.PRIVATE)
public class TrendMetrics {
    double trendScore; // last / prevAvg (>=1 là tăng)
    double changePct;  // ((last - prevAvg)/prevAvg)*100
    long lastCount;
    double prevAvg;

    public static TrendMetrics computeTrendMetrics(List<TrendPoint> pts) {
        if (pts == null || pts.isEmpty()) {
            return new TrendMetrics(0d, 0d, 0L, 0d);
        }
        // Lấy bucket cuối (gần hiện tại nhất)
        long last = pts.get(pts.size() - 1).getCount();

        // Trung bình các bucket trước đó
        double prevAvg = 0d;
        if (pts.size() > 1) {
            long sum = 0L;
            for (int i = 0; i < pts.size() - 1; i++) {
                sum += pts.get(i).getCount();
            }
            prevAvg = (double) sum / (pts.size() - 1);
        }

        // Tránh chia 0
        final double EPS = 1e-9;
        double score = (prevAvg <= EPS) ? (last > 0 ? last : 0d) : (last / prevAvg);
        double pct   = (prevAvg <= EPS) ? (last > 0 ? 100.0 : 0.0)
                : ((last - prevAvg) / prevAvg) * 100.0;

        return new TrendMetrics(score, pct, last, prevAvg);
    }
}
