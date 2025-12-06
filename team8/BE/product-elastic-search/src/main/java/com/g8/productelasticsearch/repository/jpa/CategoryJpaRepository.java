/*
 * @ {#} CategoryJpaRepository.java   1.0     9/24/2025
 *
 * Copyright (c) 2025 IUH. All rights reserved.
 */

package com.g8.productelasticsearch.repository.jpa;

/*
 * @description:
 * @author: Nguyen Tan Thai Duong
 * @date:   9/24/2025
 * @version:    1.0
 */

import com.g8.productelasticsearch.entities.Category;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import javax.swing.text.html.Option;
import java.util.Optional;

@Repository
public interface CategoryJpaRepository extends JpaRepository<Category, Long> {
    boolean existsByName(String name);

    Optional<Category> findByName(String name);
}
