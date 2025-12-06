package com.g8.productelasticsearch.document;

import lombok.*;
import lombok.experimental.FieldDefaults;
import org.springframework.data.annotation.Id;
import org.springframework.data.elasticsearch.annotations.*;
import org.springframework.data.elasticsearch.core.suggest.Completion;

import java.time.LocalDateTime;

@EqualsAndHashCode(callSuper = true)
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Setting(settingPath = "/elastic/products-settings.json")
@Document(indexName = "products_v2")
@Mapping(mappingPath = "/elastic/products-mapping.json")
@FieldDefaults(level = AccessLevel.PRIVATE)
public class ProductDocument extends AbstractDocument {
    @Id
    String id;
    String name;
    String description;
    Double price;
    Integer quantity;
    Long categoryId;
    String categoryName;
    Long brandId;
    String brandName;
    Completion suggest;
    @Builder.Default
    String status = "ACTIVE";
    @Builder.Default
    Boolean isApproved = false;
    @Field(type = FieldType.Long)
    Long createdBy;
}
