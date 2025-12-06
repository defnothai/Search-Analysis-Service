/*
 * @ {#} BrandMapper.java   1.0     9/27/2025
 *
 * Copyright (c) 2025 IUH. All rights reserved.
 */

package com.g8.productelasticsearch.mapper;

import com.g8.productelasticsearch.dto.response.BrandResponse;
import com.g8.productelasticsearch.entities.Brand;
import org.mapstruct.Mapper;

/*
 * @description:
 * @author: Nguyen Tan Thai Duong
 * @date:   9/27/2025
 * @version:    1.0
 */

@Mapper(componentModel = "spring")
public interface BrandMapper {
    BrandResponse toResponse(Brand brand);
}

