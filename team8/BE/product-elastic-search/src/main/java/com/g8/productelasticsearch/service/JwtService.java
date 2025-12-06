/*
 * @ {#} JwtService.java   1.0     9/25/2025
 *
 * Copyright (c) 2025 IUH. All rights reserved.
 */

package com.g8.productelasticsearch.service;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import org.springframework.stereotype.Service;

import java.util.Date;

/*
 * @description:
 * @author: Nguyen Tan Thai Duong
 * @date:   9/25/2025
 * @version:    1.0
 */
@Service
public class JwtService {

    private static final String SECRET = "KviWlaAC2U1IKQ/zKfbmRE2VKEOCbr4vuNa22KBgoV4=";
    private static final long ACCESS_TOKEN_TTL = 5 * 60 * 1000;
    private static final long REFRESH_TOKEN_TTL = 7 * 24 * 3600 * 1000;

    public String generateJwtToken(String username) {
        long expirationDate = System.currentTimeMillis() + ACCESS_TOKEN_TTL;
        return Jwts.builder()
                .setHeaderParam("typ", "JWT")
                .setSubject(username)
                .claim("type", "access_token")
                .setIssuedAt(currentDate())
                .setExpiration(new Date(expirationDate))
                .signWith(SignatureAlgorithm.HS256, SECRET.getBytes())
                .compact();
    }

    public String generateRefreshToken(String username) {
        long expirationDate = System.currentTimeMillis() + REFRESH_TOKEN_TTL;
        return Jwts.builder()
                .setHeaderParam("typ", "JWT")
                .setSubject(username)
                .claim("type", "refresh_token")
                .setIssuedAt(currentDate())
                .setExpiration(new Date(expirationDate))
                .signWith(SignatureAlgorithm.HS256, SECRET.getBytes())
                .compact();
    }

    public Claims extractClaims(String token) {
        return Jwts.parser()
                .setSigningKey(SECRET.getBytes())
                .build()
                .parseSignedClaims(token)
                .getBody();
    }

    public Date extractExpiration(String token) {
        return extractClaims(token).getExpiration();
    }

    public String extractSubject(String token) {
        return extractClaims(token).getSubject();
    }

    public String extractTokenType(String token) {
        return (String) extractClaims(token).get("type");
    }

    public boolean validateToken(String jwtToken) {
        return extractExpiration(jwtToken).after(new Date());
    }

    private Date currentDate() {
        return new Date();
    }
}

