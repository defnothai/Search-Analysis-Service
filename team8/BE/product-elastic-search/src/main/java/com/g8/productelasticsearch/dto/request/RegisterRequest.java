/*
 * @ {#} RegisterRequest.java   1.0     9/24/2025
 *
 * Copyright (c) 2025 IUH. All rights reserved.
 */

package com.g8.productelasticsearch.dto.request;

public record RegisterRequest(
        String username,
        String password,
        String email
) {
}
