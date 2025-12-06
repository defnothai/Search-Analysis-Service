/*
 * @ {#} CategoryService.java   1.0     9/27/2025
 *
 * Copyright (c) 2025 IUH. All rights reserved.
 */

package com.g8.productelasticsearch.service;

import com.g8.productelasticsearch.dto.request.CategoryRequest;
import com.g8.productelasticsearch.dto.response.CategoryResponse;
import com.g8.productelasticsearch.entities.Category;
import com.g8.productelasticsearch.mapper.CategoryMapper;
import com.g8.productelasticsearch.repository.jpa.CategoryJpaRepository;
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
public class CategoryService {
    CategoryJpaRepository categoryJpaRepository;
    CategoryMapper categoryMapper;
    ActivityLogService activityLogService;
    SecurityContextHelper securityContextHelper;

    public CategoryResponse createCategory(CategoryRequest request) {
        try {
            if (categoryJpaRepository.existsByName(request.name())) {
                activityLogService.logResourceActivity("CREATE_FAILED", "CATEGORY", null,
                        "Category creation failed: name already exists - " + request.name(), request);
                throw new IllegalArgumentException("Category with name " + request.name() + " already exists");
            }

            var category = categoryJpaRepository.save(
                    Category.builder()
                            .name(request.name())
                            .description(request.description())
                            .build()
            );

            // Log successful creation
            activityLogService.logResourceActivity("CREATE", "CATEGORY", category.getId(),
                    "Category created successfully: " + category.getName(), request);

            return categoryMapper.toResponse(category);
        } catch (IllegalArgumentException e) {
            // Already logged above
            throw e;
        } catch (Exception e) {
            activityLogService.logResourceActivity("CREATE_FAILED", "CATEGORY", null,
                    "Category creation failed with error: " + e.getMessage(), request);
            throw e;
        }
    }

    public CategoryResponse updateCategory(Long id, CategoryRequest request) {
        try {
            var category = categoryJpaRepository.findById(id)
                    .orElseThrow(() -> {
                        activityLogService.logResourceActivity("UPDATE_FAILED", "CATEGORY", id,
                                "Category update failed: category not found", request);
                        return new IllegalArgumentException("Category with id " + id + " not found");
                    });

            String oldName = category.getName();
            category.setName(request.name());
            category.setDescription(request.description());
            category = categoryJpaRepository.save(category);

            // Log successful update
            activityLogService.logResourceActivity("UPDATE", "CATEGORY", category.getId(),
                    "Category updated successfully: " + oldName + " -> " + category.getName(), request);

            return categoryMapper.toResponse(category);
        } catch (IllegalArgumentException e) {
            // Already logged above
            throw e;
        } catch (Exception e) {
            activityLogService.logResourceActivity("UPDATE_FAILED", "CATEGORY", id,
                    "Category update failed with error: " + e.getMessage(), request);
            throw e;
        }
    }

    public CategoryResponse getCategoryById(Long id) {
        var category = categoryJpaRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Category with id " + id + " not found"));
        return categoryMapper.toResponse(category);
    }

    public List<CategoryResponse> getAllCategories() {
        var categories = categoryJpaRepository.findAll();
        return categories.stream()
                .map(categoryMapper::toResponse)
                .toList();
    }

    public void uploadCategories(List<MultipartFile> files) throws IOException {
        String username = securityContextHelper.isAuthenticated() ?
                securityContextHelper.getCurrentUsername() : "anonymous";

        try {
            Set<Category> categories = new HashSet<>();
            for (MultipartFile file : files) {
                categories.addAll(parseCSV(file));
            }
            categoryJpaRepository.saveAll(categories);

            // Log successful upload
            activityLogService.logBulkActivity("UPLOAD", "CATEGORY", categories.size(),
                    "Categories uploaded successfully by user: " + username);

        } catch (Exception e) {
            // Log failed upload
            activityLogService.logBulkActivity("UPLOAD_FAILED", "CATEGORY", 0,
                    "Categories upload failed by user: " + username + ". Error: " + e.getMessage());
            throw e;
        }
    }

    private Set<Category> parseCSV(MultipartFile file) throws IOException {
        try (Reader reader = new BufferedReader(
                new InputStreamReader(file.getInputStream(), StandardCharsets.UTF_8))) {

            // Skip BOM nếu có
            reader.mark(1);
            if (reader.read() != 0xFEFF) {
                reader.reset();
            }
            HeaderColumnNameMappingStrategy<CategoryCsvRepresentation> strategy =
                    new HeaderColumnNameMappingStrategy<>();
            strategy.setType(CategoryCsvRepresentation.class);
            CsvToBean<CategoryCsvRepresentation> csvToBean = new CsvToBeanBuilder<CategoryCsvRepresentation>(reader)
                    .withMappingStrategy(strategy)
                    .withIgnoreEmptyLine(true)
                    .withIgnoreLeadingWhiteSpace(true)
                    .build();
            return csvToBean.parse()
                    .stream()
                    .map(csvLine -> {
                                return Category.builder()
                                        .name(csvLine.getName())
                                        .description(csvLine.getDescription())
                                        .build();
                            }
                    )
                    .collect(Collectors.toSet());
        }
    }
}

