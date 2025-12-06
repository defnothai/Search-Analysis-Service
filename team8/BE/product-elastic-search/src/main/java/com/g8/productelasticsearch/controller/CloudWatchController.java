/*
 * @ {#} CloudWatchController.java   1.0     10/4/2025
 *
 * Copyright (c) 2025 IUH. All rights reserved.
 */

package com.g8.productelasticsearch.controller;

import com.g8.productelasticsearch.service.CloudWatchService;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/logs")
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE,makeFinal = true)
public class CloudWatchController {
    CloudWatchService cloudWatchService;

    @PostMapping("/publish/{message}")
    public ResponseEntity<String> logMessageToCloudWatch(@PathVariable("message") String message) {
        cloudWatchService.logMessageToCloudWatch(message);
        return ResponseEntity.ok("Log message sent to CloudWatch: " + message);
    }

}

