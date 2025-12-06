/*
 * @ {#} ProductCsvRepreentation.java   1.0     9/29/2025
 *
 * Copyright (c) 2025 IUH. All rights reserved.
 */

package com.g8.productelasticsearch.util;

import com.opencsv.bean.CsvBindByName;
import lombok.*;
import lombok.experimental.FieldDefaults;

/*
 * @description:
 * @author: Nguyen Tan Thai Duong
 * @date:   9/29/2025
 * @version:    1.0
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@FieldDefaults(level = AccessLevel.PRIVATE)
public class ProductCsvRepresentation {
    @CsvBindByName(column = "name", required = true)
    String name;
    @CsvBindByName(column = "description")
    String description;
    @CsvBindByName(column = "price")
    Double price;
    @CsvBindByName(column = "quantity")
    Integer quantity;
    @CsvBindByName(column = "categoryName")
    String categoryName;
    @CsvBindByName(column = "brandName")
    String brandName;
    @CsvBindByName
    String status;
    @CsvBindByName
    Boolean isApproved;
}

