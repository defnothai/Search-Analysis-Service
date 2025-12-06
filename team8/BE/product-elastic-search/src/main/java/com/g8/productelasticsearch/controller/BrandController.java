/*
 * @ {#} BrandController.java   1.0     9/27/2025
 *
 * Copyright (c) 2025 IUH. All rights reserved.
 */

package com.g8.productelasticsearch.controller;

import com.g8.productelasticsearch.dto.request.BrandRequest;
import com.g8.productelasticsearch.dto.response.ApiResponse;
import com.g8.productelasticsearch.dto.response.BrandResponse;
import com.g8.productelasticsearch.entities.Brand;
import com.g8.productelasticsearch.service.BrandService;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;

@RestController
@RequestMapping("/api/brands")
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class BrandController {
    BrandService brandService;

    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping
    public ResponseEntity<ApiResponse<?>> createBrand(@RequestBody BrandRequest request) {
        BrandResponse brand = brandService.createBrand(request);
        return ResponseEntity.ok(ApiResponse.success(brand, "Brand created successfully"));
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<?>> updateBrand(@PathVariable Long id, @RequestBody BrandRequest request) {
        BrandResponse brand = brandService.updateBrand(id, request);
        return ResponseEntity.ok(ApiResponse.success(brand, "Brand updated successfully"));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<?>> getBrandById(@PathVariable Long id) {
        BrandResponse brand = brandService.getBrandById(id);
        return ResponseEntity.ok(ApiResponse.success(brand, "Brand retrieved successfully"));
    }

    @GetMapping
    public ResponseEntity<ApiResponse<?>> getAllBrands() {
        var brands = brandService.getAllBrands();
        return ResponseEntity.ok(ApiResponse.success(brands, "Brands retrieved successfully"));
    }

    @PostMapping(value = "/upload", consumes = {"multipart/form-data"})
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<?>> uploadBrands(@RequestParam("file") List<MultipartFile> files) throws IOException {
        brandService.uploadBrands(files);
        return ResponseEntity.ok(ApiResponse.success(null, "Brands uploaded successfully"));
    }
}

