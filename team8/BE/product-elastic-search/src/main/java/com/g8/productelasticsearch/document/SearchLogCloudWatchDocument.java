/*
 * @ {#} SearchLogCloudWatchDocument.java   1.0     10/4/2025
 *
 * Copyright (c) 2025 IUH. All rights reserved.
 */

package com.g8.productelasticsearch.document;


import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.elasticsearch.annotations.Document;
import org.springframework.data.elasticsearch.annotations.Field;
import org.springframework.data.elasticsearch.annotations.FieldType;

import java.time.LocalDateTime;
import java.util.Map;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Document(indexName = "search-logs-cloudwatch")
public class SearchLogCloudWatchDocument {
    @Id
    private String id;

    @Field(type = FieldType.Long)
    private Long userId;

    @Field(type = FieldType.Keyword)
    private String username;

    @Field(type = FieldType.Keyword)
    private String sessionId;

    @Field(type = FieldType.Text)
    private String searchQuery;

    @Field(type = FieldType.Object)
    private Map<String, Object> filters;

    @Field(type = FieldType.Integer)
    private Integer page;

    @Field(type = FieldType.Integer)
    private Integer size;

    @Field(type = FieldType.Long)
    private Long totalResults;

    @Field(type = FieldType.Long)
    private Long executionTimeMs;

    @Field(type = FieldType.Date)
    private LocalDateTime timestamp;

    @Field(type = FieldType.Keyword)
    private String logGroup;

    @Field(type = FieldType.Keyword)
    private String logStream;

    @Field(type = FieldType.Keyword)
    private String source;

    @Field(type = FieldType.Boolean)
    private boolean isAuthenticated;
}

