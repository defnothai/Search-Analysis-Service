/*
 * @ {#} CloudWatchSyncController.java   1.0     10/4/2025
 *
 * Copyright (c) 2025 IUH. All rights reserved.
 */

package com.g8.productelasticsearch.controller;

import com.g8.productelasticsearch.service.CloudWatchToElasticSyncService;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("api/admin/cloudwatch-sync")
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
@PreAuthorize("hasRole('ADMIN')")
public class CloudWatchSyncController {
    CloudWatchToElasticSyncService syncService;

    @PostMapping("/manual/{hours}")
    public ResponseEntity<String> performManualSync(@PathVariable("hours") int hours) {
        try {
            syncService.performManualSync(hours);
            return ResponseEntity.ok("Manual sync initiated for the past " + hours + " hours.");
        } catch (Exception e) {
            return ResponseEntity.internalServerError()
                    .body("Sync failed: " + e.getMessage());
        }
    }

    @PostMapping("/immediate")
    public ResponseEntity<String> performImmediateSync() {
        try {
            syncService.performManualSync(1); // Last 1 hour
            return ResponseEntity.ok("Immediate sync completed");
        } catch (Exception e) {
            return ResponseEntity.internalServerError()
                    .body("Immediate sync failed: " + e.getMessage());
        }
    }
}

