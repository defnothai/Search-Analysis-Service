/*
 * @ {#} TokenRepository.java   1.0     9/27/2025
 *
 * Copyright (c) 2025 IUH. All rights reserved.
 */

package com.g8.productelasticsearch.repository.jpa;

import com.g8.productelasticsearch.entities.Token;
import jakarta.transaction.Transactional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

/*
 * @description:
 * @author: Nguyen Tan Thai Duong
 * @date:   9/27/2025
 * @version:    1.0
 */
@Repository
public interface TokenRepository extends JpaRepository<Token, Long> {
    @Query(value = """
            SELECT t FROM Token t INNER JOIN User u ON t.user.id = u.id
            WHERE u.id = :id AND (t.isRevoked = false)
            """)
    List<Token> findAllValidTokenByUser(Long id);

    @Query("SELECT t FROM Token t WHERE t.refreshToken = :refreshToken AND t.isRevoked = false")
    Optional<Token> findByRefreshTokenAndRevokedFalse(String refreshToken);

    @Modifying
    @Transactional
    @Query("DELETE FROM Token t WHERE t.expirationDate < :now")
    void deleteAllExpiredSince(@Param("now") Instant now);

    @Modifying
    @Transactional
    @Query("DELETE FROM Token t WHERE t.isRevoked = true AND t.expirationDate < :threshold")
    void deleteAllRevokedOlderThan(@Param("threshold") Instant threshold);
}

