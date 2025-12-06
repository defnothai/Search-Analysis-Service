package com.g8.productelasticsearch.document;


import lombok.*;
import lombok.experimental.FieldDefaults;
import org.springframework.data.annotation.Id;
import org.springframework.data.elasticsearch.annotations.Document;
import org.springframework.data.elasticsearch.annotations.Mapping;
import org.springframework.data.elasticsearch.annotations.Setting;

import java.time.Instant;
import java.util.Map;

@Builder
@Document(indexName = "user-search-logs")
@Setting(settingPath = "/elastic/user-search-logs-settings.json")
@Mapping(mappingPath = "/elastic/user-search-logs-mapping.json")
@FieldDefaults(level = AccessLevel.PRIVATE)
@Data
@NoArgsConstructor
@AllArgsConstructor
public class SearchLogDocument {
    @Id
    String id;
    Instant timestamp; // Thời gian của log
    String traceId; // id để correlate với system logs
    Long userId;
    String sessionId; // gom nhiều sự kiện trong cùng một phiên
    String searchTerm;
    Map<String,Object> filters;
    Integer page;
    Integer size;
    Long resultsCount;
    Long latencyMs;
}
