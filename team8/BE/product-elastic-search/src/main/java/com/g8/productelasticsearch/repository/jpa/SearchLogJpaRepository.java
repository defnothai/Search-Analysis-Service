/*
 * @ {#} SearchLogJpaRepository.java   1.0     9/24/2025
 *
 * Copyright (c) 2025 IUH. All rights reserved.
 */

package com.g8.productelasticsearch.repository.jpa;

import com.g8.productelasticsearch.entities.SearchLog;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

/*
 * @description:
 * @author: Nguyen Tan Thai Duong
 * @date:   9/24/2025
 * @version:    1.0
 */
@Repository
public interface SearchLogJpaRepository extends JpaRepository<SearchLog, Long> {
}
