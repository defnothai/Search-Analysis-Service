package com.g8.productelasticsearch.service;

import com.g8.productelasticsearch.document.ProductDocument;
import com.g8.productelasticsearch.dto.request.ProductRequest;
import com.g8.productelasticsearch.dto.request.SearchRequestParameters;
import com.g8.productelasticsearch.dto.request.SuggestionRequestParameters;
import com.g8.productelasticsearch.dto.response.*;
import com.g8.productelasticsearch.entities.Brand;
import com.g8.productelasticsearch.entities.Category;
import com.g8.productelasticsearch.entities.Product;
import com.g8.productelasticsearch.entities.User;
import com.g8.productelasticsearch.enums.ProductStatus;
import com.g8.productelasticsearch.mapper.ProductMapper;
import com.g8.productelasticsearch.repository.jpa.BrandJpaRepository;
import com.g8.productelasticsearch.repository.jpa.CategoryJpaRepository;
import com.g8.productelasticsearch.repository.jpa.ProductJpaRepository;
import com.g8.productelasticsearch.repository.elastic.ProductElasticRepository;
import com.g8.productelasticsearch.repository.jpa.UserJpaRepository;
import com.g8.productelasticsearch.search.SearchFilters;
import com.g8.productelasticsearch.search.SearchMeta;
import com.g8.productelasticsearch.search.proxy.ElasticSearchProxy;
import com.g8.productelasticsearch.search.query.QueryType;
import com.g8.productelasticsearch.util.ElasticConstants;
import com.g8.productelasticsearch.util.NativeQueryBuilder;
import com.g8.productelasticsearch.util.ProductCsvRepresentation;
import com.g8.productelasticsearch.util.SecurityContextHelper;
import com.opencsv.bean.CsvToBean;
import com.opencsv.bean.CsvToBeanBuilder;
import com.opencsv.bean.HeaderColumnNameMappingStrategy;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.elasticsearch.client.elc.NativeQuery;
import org.springframework.data.elasticsearch.core.ElasticsearchOperations;
import org.springframework.data.elasticsearch.core.SearchHit;
import org.springframework.data.elasticsearch.core.SearchHitSupport;
import org.springframework.data.elasticsearch.core.SearchHits;
import org.springframework.data.elasticsearch.core.suggest.Completion;
import org.springframework.data.elasticsearch.core.suggest.response.Suggest;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.web.context.request.RequestAttributes;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.multipart.MultipartFile;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@Service
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
@RequiredArgsConstructor
@Slf4j
public class ProductService {

    ProductElasticRepository productElasticRepository;
    ProductMapper productMapper;
    ElasticSearchProxy<ProductDocument, ProductResponse> elasticSearchProxy;
    ProductJpaRepository productJpaRepository;
    BrandJpaRepository brandJpaRepository;
    CategoryJpaRepository categoryJpaRepository;
    ElasticsearchOperations elasticsearchOperations;
    SecurityContextHelper securityContextHelper;
    UserJpaRepository userJpaRepository;
    SearchLogService searchLogService;
    CloudWatchService cloudWatchService;
    ActivityLogService activityLogService;

    // TODO: handle exception, integrate debezium
    public ProductResponse createProduct(ProductRequest request) {
        try {
            // db
            Product product = productMapper.toProduct(request);
            Brand brand = brandJpaRepository.findById(request.getBrandId()).orElse(null);
            Category category = categoryJpaRepository.findById(request.getCategoryId()).orElse(null);
            product.setBrand(brand);
            product.setCategory(category);
            // Set createdBy if user is authenticated
            if (securityContextHelper.isAuthenticated()) {
                String username = securityContextHelper.getCurrentUsername();
                User currentUser = userJpaRepository.findByUsername(username).orElse(null);
                if (currentUser != null) {
                    product.setCreatedBy(currentUser.getId());
                }
            }
            product = productJpaRepository.save(product);

            // Log product creation
            activityLogService.logResourceActivity("CREATE", "PRODUCT", product.getId(),
                    "Product created: " + product.getName(), request);

            // document
            ProductDocument document = productMapper.toDocument(product);
            document.setBrandName(product.getBrand().getName());
            document.setCategoryName(product.getCategory().getName());
            document.setCreatedBy(product.getCreatedBy());
            document.setSuggest(new Completion(List.of(
                    product.getName(),
                    product.getDescription(),
                    document.getCategoryName(),
                    document.getBrandName()
            )));
            productElasticRepository.save(document);

            return productMapper.toResponse(document);
        } catch (Exception e) {
            activityLogService.logResourceActivity("CREATE_FAILED", "PRODUCT", null,
                    "Failed to create product: " + e.getMessage(), request);
            throw e;
        }
    }

    public List<String> fetchSuggestions(SuggestionRequestParameters parameters) {
        log.info("fetchSuggestions: {}", parameters);
        NativeQuery query = NativeQueryBuilder.toSuggestQuery(parameters);
        SearchHits<Object> searchHit = elasticsearchOperations
                .search(query, Object.class, ElasticConstants.Index.PRODUCTS);

        return Optional.ofNullable(searchHit.getSuggest())
                .map(suggest -> suggest.getSuggestion(ElasticConstants.Suggestion.SUGGEST_NAME))
                .stream()
                .map(Suggest.Suggestion::getEntries)
                .flatMap(Collection::stream)
                .map(Suggest.Suggestion.Entry::getOptions)
                .flatMap(Collection::stream)
                .map(Suggest.Suggestion.Entry.Option::getText)
                .distinct()
                .toList();
    }

    public SearchResponse search(SearchRequestParameters parameters, boolean isSearched) {
        log.info("=== SEARCH DEBUG START ===");
        log.info("Original parameters: {}", parameters);

        // Enrich parameters with user context
        enrichSearchParametersWithUserContext(parameters);
        log.info("Enriched parameters: {}", parameters);

        // Build Elasticsearch query
        var query = NativeQueryBuilder.toSearchQuery(parameters);
        log.info("Generated query: {}", query.getQuery());
        log.info("Query string: {}", query.getQuery().toString());

        // Execute search and measure execution time
        long startTime = System.currentTimeMillis();
        var searchHits = this.elasticsearchOperations.search(query, ProductResponse.class, ElasticConstants.Index.PRODUCTS);
        long executionTime = System.currentTimeMillis() - startTime;
        log.info("Search hits total: {}", searchHits.getTotalHits());
        log.info("Search hits count: {}", searchHits.getSearchHits().size());

        // Build response
        var response = buildResponse(parameters, searchHits);
        log.info("Final response: results={}, totalElements={}",
                response.getResults().size(), response.getPagination().getTotalElements());
        log.info("=== SEARCH DEBUG END ===");
        if (isSearched) {
            logSearchActivity(parameters, response, searchHits);
        }
        // Log search activity to both local system and CloudWatch
        try {
            logSearchActivity(parameters, response, searchHits);
            cloudWatchService.logSearchActivity(parameters, response, executionTime);
        } catch (Exception e) {
            log.error("Failed to log search activity", e);
        }

        return response;
    }

    private SearchResponse logSearchActivity(SearchRequestParameters parameters, SearchResponse response, SearchHits<ProductResponse> searchHits) {
        // Collect applied filters
        var filters = new HashMap<String, Object>();
        if (parameters.getBrand() != null) filters.put("brand", parameters.getBrand());
        if (parameters.getCategory() != null) filters.put("category", parameters.getCategory());
        if (parameters.getMinPrice() != null || parameters.getMaxPrice() != null) {
            var price = new HashMap<String, Object>();
            price.put("min", parameters.getMinPrice());
            price.put("max", parameters.getMaxPrice());
            filters.put("price", price);
        }

        // Get sessionId from RequestAttributes
        String sessionId = Optional.ofNullable(
                (String) RequestContextHolder.getRequestAttributes()
                        .getAttribute("sid", RequestAttributes.SCOPE_REQUEST)
        ).orElse(null);

        Long userId = null;
        String username = null;

        // Handle both authenticated and anonymous users
        if (securityContextHelper.isAuthenticated()) {
            username = SecurityContextHolder.getContext().getAuthentication().getName();
            User user = userJpaRepository.findByUsername(username).orElse(null);
            if (user != null) {
                userId = user.getId();
                log.info("Authenticated user found: {} with ID: {}", username, userId);
            } else {
                log.warn("Authenticated user not found in database: {}", username);
            }
        } else {
            log.info("Anonymous user with session ID: {}", sessionId);
        }

        // Log search activity regardless of authentication status
        searchLogService.logSearch(
                userId, // null for anonymous users
                sessionId,
                parameters.getQuery(),
                filters,
                parameters.getPage(),
                parameters.getSize(),
                response.getPagination().getTotalElements(),
                searchHits.getExecutionDuration().toMillis()
        );
        return response;
    }

    private SearchResponse buildResponse(SearchRequestParameters parameters, SearchHits<ProductResponse> searchHits) {
        var results = searchHits.getSearchHits()
                .stream()
                .map(SearchHit::getContent)
                .toList();
        var searchPage = SearchHitSupport.searchPageFor(searchHits, PageRequest.of(parameters.getPage(), parameters.getSize()));
        var pagination = new Pagination(
                searchPage.getNumber(),
                searchPage.getNumberOfElements(),
                searchPage.getTotalElements(),
                searchPage.getTotalPages()
        );
        return new SearchResponse(
                results,
                pagination,
                searchHits.getExecutionDuration().toMillis()
        );
    }

    public SearchResponse adminSearch(SearchRequestParameters parameters) {
        // Force admin context
        parameters.setCurrentUserRole("ADMIN");
        if (securityContextHelper.isAuthenticated()) {
            parameters.setCurrentUsername(securityContextHelper.getCurrentUsername());
        }

        log.info("admin search request: {}", parameters);
        var query = NativeQueryBuilder.toSearchQuery(parameters);
        log.info("admin bool query: {}", query.getQuery());

        var searchHits = this.elasticsearchOperations.search(query, ProductResponse.class, ElasticConstants.Index.PRODUCTS);
        return buildResponse(parameters, searchHits);
    }

    // Hàm giúp bổ sung ngữ cảnh người dùng vào tham số tìm kiếm
    private void enrichSearchParametersWithUserContext(SearchRequestParameters parameters) {
        if (securityContextHelper.isAuthenticated()) {
            String currentUsername = securityContextHelper.getCurrentUsername();
            parameters.setCurrentUsername(currentUsername);

            // Determine user role
            if (securityContextHelper.isAdmin()) {
                parameters.setCurrentUserRole("ADMIN");
                log.info("User {} identified as ADMIN", currentUsername);
            } else {
                parameters.setCurrentUserRole("USER");
                log.info("User {} identified as regular USER", currentUsername);

                // Get actual user ID for regular users only
                try {
                    User currentUser = userJpaRepository.findByUsername(currentUsername).orElse(null);
                    if (currentUser != null) {
                        parameters.setCurrentUserId(currentUser.getId());
                        log.info("User ID set to: {}", currentUser.getId());
                    } else {
                        log.warn("User not found in database for username: {}", currentUsername);
                    }
                } catch (Exception e) {
                    log.error("Error getting user ID for username: {}", currentUsername, e);
                }
            }
        } else {
            // Anonymous users see only approved and active products
            parameters.setCurrentUserRole("ANONYMOUS");
            log.info("Anonymous user detected");
        }

        // Set default values for role-based parameters if not explicitly set
        if (parameters.getIncludeInactive() == null) {
            parameters.setIncludeInactive(false);
        }
        if (parameters.getIncludeDeleted() == null) {
            parameters.setIncludeDeleted(false);
        }

        log.info("Search parameters enriched: role={}, userId={}, includeInactive={}, includeDeleted={}",
                parameters.getCurrentUserRole(), parameters.getCurrentUserId(),
                parameters.getIncludeInactive(), parameters.getIncludeDeleted());
    }

    public List<ProductResponse> findAll() {
        List<ProductDocument> products = new ArrayList<>();
        productElasticRepository.findAll().forEach(products::add);
        return products.stream()
                .map(productMapper::toResponse)
                .toList();
    }

    public ProductResponse getProduct(String id) {
        return productMapper.toResponse(productElasticRepository.findById(id).orElse(null));
    }

    public List<ProductResponse> search(SearchFilters filters) throws IOException {
        return elasticSearchProxy.search(
                filters,
                new SearchMeta(List.of("name", "description"), "products_v2", QueryType.MATCH),
                ProductDocument.class
        );
    }

    public void uploadProducts(List<MultipartFile> files) throws IOException {
        // Query toàn bộ Brand và Category trước
        Map<String, Brand> brandMap = brandJpaRepository.findAll()
                .stream()
                .collect(Collectors.toMap(Brand::getName, brand -> brand));
        Map<String, Category> categoryMap = categoryJpaRepository.findAll()
                .stream()
                .collect(Collectors.toMap(Category::getName, category -> category));

        // Get current user for createdBy
        Long currentUserId = null;
        String username = "anonymous";
        if (securityContextHelper.isAuthenticated()) {
            username = securityContextHelper.getCurrentUsername();
            User currentUser = userJpaRepository.findByUsername(username).orElse(null);
            if (currentUser != null) {
                currentUserId = currentUser.getId();
            }
        }

        Set<Product> products = new HashSet<>();
        try {
            for (MultipartFile file : files) {
                products.addAll(parseCSV(file, brandMap, categoryMap, currentUserId));
            }
            productJpaRepository.saveAll(products);
            productElasticRepository.saveAll(
                    products.stream()
                            .map(product -> {
                                ProductDocument document = productMapper.toDocument(product);
                                String brandName = (product.getBrand() != null) ? product.getBrand().getName() : null;
                                String categoryName = (product.getCategory() != null) ? product.getCategory().getName() : null;
                                document.setBrandName(brandName);
                                document.setCategoryName(categoryName);

                                // Tạo danh sách suggest không chứa phần tử null
                                List<String> suggestList = Stream.of(
                                        product.getName(),
                                        product.getDescription(),
                                        categoryName,
                                        brandName
                                ).filter(Objects::nonNull).toList();

                                document.setSuggest(new Completion(suggestList));
                                return document;
                            })
                            .toList()
            );

            // Log success to CloudWatch
            activityLogService.logBulkActivity("UPLOAD_PRODUCTS", "PRODUCT", products.size(),
                    "Uploaded products successfully by user: " + username);

        } catch (Exception e) {
            // Log failure to CloudWatch
            activityLogService.logBulkActivity("UPLOAD_PRODUCTS_FAILED", "PRODUCT", 0,
                    "Failed to upload products by user: " + username + ". Error: " + e.getMessage());
            throw e; // Re-throw the exception after logging
        }
    }

    private Set<Product> parseCSV(MultipartFile file, Map<String, Brand> brandMap, Map<String, Category> categoryMap, Long currentUserId) throws IOException {
        try (Reader reader = new BufferedReader(
                new InputStreamReader(file.getInputStream(), StandardCharsets.UTF_8))) {

            // Skip BOM nếu có
            reader.mark(1);
            if (reader.read() != 0xFEFF) {
                reader.reset();
            }
            HeaderColumnNameMappingStrategy<ProductCsvRepresentation> strategy =
                    new HeaderColumnNameMappingStrategy<>();
            strategy.setType(ProductCsvRepresentation.class);
            CsvToBean<ProductCsvRepresentation> csvToBean = new CsvToBeanBuilder<ProductCsvRepresentation>(reader)
                    .withMappingStrategy(strategy)
                    .withIgnoreEmptyLine(true)
                    .withIgnoreLeadingWhiteSpace(true)
                    .build();
            return csvToBean.parse()
                    .stream()
                    .map(csvLine -> {
                                // Tìm Brand theo name từ Map, nếu chưa có thì tạo mới và thêm vào Map
                                Brand brand = null;
                                if (csvLine.getBrandName() != null && !csvLine.getBrandName().isEmpty()) {
                                    brand = brandMap.computeIfAbsent(csvLine.getBrandName(), name -> {
                                        Brand newBrand = Brand.builder()
                                                .name(name)
                                                .build();
                                        return brandJpaRepository.save(newBrand);
                                    });
                                }

                                // Tìm Category theo name từ Map, nếu chưa có thì tạo mới và thêm vào Map
                                Category category = null;
                                if (csvLine.getCategoryName() != null && !csvLine.getCategoryName().isEmpty()) {
                                    category = categoryMap.computeIfAbsent(csvLine.getCategoryName(), name -> {
                                        Category newCategory = Category.builder()
                                                .name(name)
                                                .build();
                                        return categoryJpaRepository.save(newCategory);
                                    });
                                }

                                // Lấy status và isApproved từ CSV, nếu null thì dùng default
                                String status = (csvLine.getStatus() != null && !csvLine.getStatus().isEmpty())
                                        ? csvLine.getStatus() : "ACTIVE";
                                Boolean isApproved = (csvLine.getIsApproved() != null)
                                        ? csvLine.getIsApproved() : false;
                                return Product.builder()
                                        .name(csvLine.getName())
                                        .description(csvLine.getDescription())
                                        .price(csvLine.getPrice())
                                        .quantity(csvLine.getQuantity())
                                        .brand(brand)
                                        .category(category)
                                        .createdBy(currentUserId)
                                        .status(ProductStatus.valueOf(status))
                                        .isApproved(isApproved)
                                        .build();
                            }
                    )
                    .collect(Collectors.toSet());
        }
    }
}
