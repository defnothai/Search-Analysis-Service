/*
 * @ {#} TokenService.java   1.0     9/27/2025
 *
 * Copyright (c) 2025 IUH. All rights reserved.
 */

package com.g8.productelasticsearch.service;

import com.g8.productelasticsearch.entities.Token;
import com.g8.productelasticsearch.entities.User;
import com.g8.productelasticsearch.repository.jpa.TokenRepository;
import com.g8.productelasticsearch.repository.jpa.UserJpaRepository;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;

/*
 * @description:
 * @author: Nguyen Tan Thai Duong
 * @date:   9/27/2025
 * @version:    1.0
 */
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
@Service
public class TokenService {
    TokenRepository tokenRepository;
    UserJpaRepository userJpaRepository;

    public List<Token> findAllValidTokenByUser(Long id) {
        User user = userJpaRepository.findById(id).orElse(null);
        if (user == null) throw new RuntimeException("User not found");
        return tokenRepository.findAllValidTokenByUser(user.getId());
    }

    public Token findByRefreshTokenAndRevokedFalse(String refreshToken) {
        Token token = tokenRepository.findByRefreshTokenAndRevokedFalse(refreshToken).orElse(null);
        if (token == null) throw new RuntimeException("Token not found or revoked");
        return token;
    }

    public void revokeToken(Token token) {
        if (token == null) throw new IllegalArgumentException("Token cannot be null");
        token.setRevoked(true);
        tokenRepository.save(token);
    }

    public void saveRefreshToken(User user, String refreshToken) {
        //Revoke old tokens
        List<Token> validUserTokens = findAllValidTokenByUser(user.getId());
        if (!validUserTokens.isEmpty()) {
            validUserTokens.forEach(token -> token.setRevoked(true));
            tokenRepository.saveAll(validUserTokens);
        }
        //Save new token
        Instant expirationDate = Instant.now().plusSeconds(7 * 24 * 60 * 60); // 7 days
        Token token = Token.builder()
                .user(user)
                .refreshToken(refreshToken)
                .expirationDate(expirationDate)
                .isRevoked(false)
                .build();
        tokenRepository.save(token);
    }
}

