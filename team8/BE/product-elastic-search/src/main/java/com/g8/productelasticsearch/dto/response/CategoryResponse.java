/*
 * @ {#} CategoryResponse.java   1.0     9/27/2025
 *
 * Copyright (c) 2025 IUH. All rights reserved.
 */

package com.g8.productelasticsearch.dto.response;

public record CategoryResponse(
        Long id,
        String name,
        String description
) {
}
