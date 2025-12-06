/*
 * @ {#} BrandService.java   1.0     9/27/2025
 *
 * Copyright (c) 2025 IUH. All rights reserved.
 */

package com.g8.productelasticsearch.service;

import com.g8.productelasticsearch.dto.request.BrandRequest;
import com.g8.productelasticsearch.dto.response.BrandResponse;
import com.g8.productelasticsearch.entities.Brand;
import com.g8.productelasticsearch.entities.Category;
import com.g8.productelasticsearch.mapper.BrandMapper;
import com.g8.productelasticsearch.repository.jpa.BrandJpaRepository;
import com.g8.productelasticsearch.util.BrandCsvRepresentation;
import com.g8.productelasticsearch.util.CategoryCsvRepresentation;
import com.g8.productelasticsearch.util.SecurityContextHelper;
import com.opencsv.bean.CsvToBean;
import com.opencsv.bean.CsvToBeanBuilder;
import com.opencsv.bean.HeaderColumnNameMappingStrategy;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/*
 * @description:
 * @author: Nguyen Tan Thai Duong
 * @date:   9/27/2025
 * @version:    1.0
 */
@Service
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class BrandService {
    BrandJpaRepository brandJpaRepository;
    BrandMapper brandMapper;
    ActivityLogService activityLogService;
    SecurityContextHelper securityContextHelper;

    public BrandResponse createBrand(BrandRequest request) {
        try {
            if (brandJpaRepository.existsByName(request.name())) {
                activityLogService.logResourceActivity("CREATE_FAILED", "BRAND", null,
                        "Brand creation failed: name already exists - " + request.name(), request);
                throw new IllegalArgumentException("Brand with name " + request.name() + " already exists");
            }

            var brand = brandJpaRepository.save(
                    Brand.builder()
                            .name(request.name())
                            .country(request.country())
                            .build()
            );

            // Log successful creation
            activityLogService.logResourceActivity("CREATE", "BRAND", brand.getId(),
                    "Brand created successfully: " + brand.getName(), request);

            return brandMapper.toResponse(brand);
        } catch (IllegalArgumentException e) {
            // Already logged above
            throw e;
        } catch (Exception e) {
            activityLogService.logResourceActivity("CREATE_FAILED", "BRAND", null,
                    "Brand creation failed with error: " + e.getMessage(), request);
            throw e;
        }
    }

    public BrandResponse updateBrand(Long id, BrandRequest request) {
        try {
            var brand = brandJpaRepository.findById(id)
                    .orElseThrow(() -> {
                        activityLogService.logResourceActivity("UPDATE_FAILED", "BRAND", id,
                                "Brand update failed: brand not found", request);
                        return new IllegalArgumentException("Brand with id " + id + " not found");
                    });

            String oldName = brand.getName();
            brand.setName(request.name());
            brand.setCountry(request.country());
            brand = brandJpaRepository.save(brand);

            // Log successful update
            activityLogService.logResourceActivity("UPDATE", "BRAND", brand.getId(),
                    "Brand updated successfully: " + oldName + " -> " + brand.getName(), request);

            return brandMapper.toResponse(brand);
        } catch (IllegalArgumentException e) {
            // Already logged above
            throw e;
        } catch (Exception e) {
            activityLogService.logResourceActivity("UPDATE_FAILED", "BRAND", id,
                    "Brand update failed with error: " + e.getMessage(), request);
            throw e;
        }
    }

    public BrandResponse getBrandById(Long id) {
        var brand = brandJpaRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Brand with id " + id + " not found"));
        return brandMapper.toResponse(brand);
    }

    public List<BrandResponse> getAllBrands() {
        var brands = brandJpaRepository.findAll();
        return brands.stream()
                .map(brandMapper::toResponse)
                .toList();
    }

    public void uploadBrands(List<MultipartFile> files) throws IOException {
        String username = securityContextHelper.isAuthenticated() ?
                securityContextHelper.getCurrentUsername() : "anonymous";

        try {
            Set<Brand> brands = new HashSet<>();
            for (MultipartFile file : files) {
                brands.addAll(parseCSV(file));
            }
            brandJpaRepository.saveAll(brands);

            // Log successful upload
            activityLogService.logBulkActivity("UPLOAD", "BRAND", brands.size(),
                    "Brands uploaded successfully by user: " + username);

        } catch (Exception e) {
            // Log failed upload
            activityLogService.logBulkActivity("UPLOAD_FAILED", "BRAND", 0,
                    "Brands upload failed by user: " + username + ". Error: " + e.getMessage());
            throw e;
        }
    }

    private Set<Brand> parseCSV(MultipartFile file) throws IOException {
        try (Reader reader = new BufferedReader(
                new InputStreamReader(file.getInputStream(), StandardCharsets.UTF_8))) {

            // Skip BOM nếu có
            reader.mark(1);
            if (reader.read() != 0xFEFF) {
                reader.reset();
            }
            HeaderColumnNameMappingStrategy<BrandCsvRepresentation> strategy =
                    new HeaderColumnNameMappingStrategy<>();
            strategy.setType(BrandCsvRepresentation.class);
            CsvToBean<BrandCsvRepresentation> csvToBean = new CsvToBeanBuilder<BrandCsvRepresentation>(reader)
                    .withMappingStrategy(strategy)
                    .withIgnoreEmptyLine(true)
                    .withIgnoreLeadingWhiteSpace(true)
                    .build();
            return csvToBean.parse()
                    .stream()
                    .map(csvLine -> {
                                return Brand.builder()
                                        .name(csvLine.getName())
                                        .country(csvLine.getCountry())
                                        .build();
                            }
                    )
                    .collect(Collectors.toSet());
        }
    }
}

