package com.g8.productelasticsearch.mapper;

import com.g8.productelasticsearch.document.ProductDocument;
import com.g8.productelasticsearch.dto.request.ProductRequest;
import com.g8.productelasticsearch.dto.response.ProductResponse;
import com.g8.productelasticsearch.entities.Product;
import com.g8.productelasticsearch.entities.User;
import com.g8.productelasticsearch.search.converter.Converter;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.Named;

@Mapper(componentModel = "spring")
public interface ProductMapper extends Converter<ProductDocument, ProductResponse> {
    ProductResponse toResponse(Product product);

    @Mapping(target = "brandName", ignore = true)
    @Mapping(target = "categoryName", ignore = true)
    @Mapping(target = "suggest", ignore = true)
    @Mapping(target = "status", expression = "java(product.getStatus() != null ? product.getStatus().name() : \"ACTIVE\")")
    @Mapping(target = "isApproved", expression = "java(product.getIsApproved() != null ? product.getIsApproved() : false)")
    ProductDocument toDocument(Product product);

    Product toProduct(ProductRequest productRequest);

    ProductDocument toDocument(ProductRequest productRequest);

    @Override
    ProductResponse toResponse(ProductDocument productDocument);

    @Override
    default Class<ProductDocument> getDocumentClass() {
        return ProductDocument.class;
    }


}
