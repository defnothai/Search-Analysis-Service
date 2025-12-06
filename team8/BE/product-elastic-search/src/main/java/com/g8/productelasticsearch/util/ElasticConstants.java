package com.g8.productelasticsearch.util;

import org.springframework.data.elasticsearch.core.mapping.IndexCoordinates;

public class ElasticConstants {
    public static class Index {
        public static final IndexCoordinates PRODUCTS = IndexCoordinates.of("products_v2");
        public static final IndexCoordinates USER_SEARCH_LOGS = IndexCoordinates.of("user-search-logs");
    }

    public static class Suggestion {
        public static final String SEARCH_TERM = "suggest";
        public static final String SUGGEST_NAME = "product-suggest";
    }

    public static class Fuzzy {
        public static final String LEVEL = "1";
        public static final Integer PREFIX_LENGTH = 0;
    }

    public static class ProductFields {
        public static final String NAME = "name";
        public static final String DESCRIPTION = "description";
        public static final String PRICE = "price";
        public static final String CATEGORY_NAME = "categoryName";
        public static final String BRAND_NAME = "brandName";

        // Nếu cần cho sort/aggregate raw (keyword)
        public static final String CATEGORY_RAW = "categoryName.raw";
        public static final String BRAND_RAW = "brandName.raw";
        public static final String NAME_RAW = "name.sort";
        public static final String PRICE_RAW = "price";

    }



}
