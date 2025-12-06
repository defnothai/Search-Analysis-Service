/*
 * @ {#} RoleService.java   1.0     9/27/2025
 *
 * Copyright (c) 2025 IUH. All rights reserved.
 */

package com.g8.productelasticsearch.service;

import com.g8.productelasticsearch.entities.Role;
import com.g8.productelasticsearch.enums.UserRole;
import com.g8.productelasticsearch.repository.jpa.RoleJpaRepository;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.stereotype.Service;

import java.util.Optional;

/*
 * @description:
 * @author: Nguyen Tan Thai Duong
 * @date:   9/27/2025
 * @version:    1.0
 */
@Service
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class RoleService {
    RoleJpaRepository roleJpaRepository;

    public Role findByName(UserRole role) {
        Optional<Role> optionalRole = roleJpaRepository.findByName(role);
        if (optionalRole.isPresent()) {
            return optionalRole.get();
        } else {
            throw new RuntimeException("Role not found: " + role);
        }
    }

    public Role save(Role role) {
        if (role == null || role.getName() == null) {
            throw new IllegalArgumentException("Role or role name cannot be null");
        }
        return roleJpaRepository.save(role);
    }
}

