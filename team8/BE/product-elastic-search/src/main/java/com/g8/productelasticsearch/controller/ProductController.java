package com.g8.productelasticsearch.controller;

import com.g8.productelasticsearch.dto.request.ProductRequest;
import com.g8.productelasticsearch.dto.request.SearchRequestParameters;
import com.g8.productelasticsearch.dto.request.SuggestionRequestParameters;
import com.g8.productelasticsearch.dto.response.ApiResponse;
import com.g8.productelasticsearch.dto.response.ProductResponse;
import com.g8.productelasticsearch.dto.response.SearchResponse;
import com.g8.productelasticsearch.search.SearchFilters;
import com.g8.productelasticsearch.service.ProductService;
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
@RequestMapping("/api/products")
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
@RequiredArgsConstructor
public class ProductController {

    ProductService productService;


    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ProductResponse create(@RequestBody ProductRequest product) {
        return productService.createProduct(product);
    }

    @GetMapping
    public List<ProductResponse> findAll() {
        return productService.findAll();
    }

    @GetMapping("/suggestions")
    public List<String> getSuggestions(
            @RequestParam String prefix,
            @RequestParam(defaultValue = "10") int limit
    ) {
        var parameters = SuggestionRequestParameters.builder()
                .prefix(prefix)
                .limit(limit)
                .build();
        return productService.fetchSuggestions(parameters);
    }

    @GetMapping("/{id}")
    public ProductResponse getProduct(@PathVariable String id) {
        return productService.getProduct(id);
    }

    @PostMapping("/search")
    public List<ProductResponse> search(@RequestBody SearchFilters filters) throws IOException {
        return productService.search(filters);
    }

    @PostMapping("/multi-search")
    public SearchResponse multiSearch(@RequestBody SearchRequestParameters params) throws IOException {
        if (params.getPage() == null) params.setPage(0);
        if (params.getSize() == null) params.setSize(10);

        return productService.search(params, true);
    }

    @PostMapping(value = "/upload", consumes = {"multipart/form-data"})
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<?>> uploadProducts(@RequestPart("file") List<MultipartFile> files) throws IOException {
        productService.uploadProducts(files);
        return ResponseEntity.ok(ApiResponse.success(null, "Products uploaded successfully"));
    }

    @PostMapping("/admin-search")
    @PreAuthorize("hasRole('ADMIN')")
    public SearchResponse adminSearch(@RequestBody SearchRequestParameters params) throws IOException {
        // Set default pagination if not provided
        if (params.getPage() == null) params.setPage(0);
        if (params.getSize() == null) params.setSize(10);

        return productService.adminSearch(params);
    }
}
