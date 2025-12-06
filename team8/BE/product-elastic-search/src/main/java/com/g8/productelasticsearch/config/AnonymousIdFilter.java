package com.g8.productelasticsearch.config;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Optional;

@Component
public class AnonymousIdFilter extends OncePerRequestFilter {
    public static final String COOKIE_NAME = "sid";

    @Override
    protected void doFilterInternal(HttpServletRequest req, HttpServletResponse res, FilterChain chain)
            throws ServletException, IOException {

        String sid = null;
        Cookie[] cookies = req.getCookies();
        if (cookies != null) {
            for (Cookie c : cookies) {
                if (COOKIE_NAME.equals(c.getName())) { sid = c.getValue(); break; }
            }
        }

        if (sid == null || sid.isBlank()) {
            boolean loggedIn = Optional.ofNullable(SecurityContextHolder.getContext().getAuthentication())
                    .map(a -> a.isAuthenticated()
                            && !"anonymousUser".equalsIgnoreCase(String.valueOf(a.getPrincipal())))
                    .orElse(false);

            if (!loggedIn) {
                sid = java.util.UUID.randomUUID().toString();
                Cookie cookie = new Cookie(COOKIE_NAME, sid);
                cookie.setPath("/");
                cookie.setHttpOnly(true);
                cookie.setSecure(true);
                cookie.setMaxAge(60 * 60 * 24 * 365);
                cookie.setAttribute("SameSite", "Lax");
                res.addCookie(cookie);
            }
        }

        if (sid != null && !sid.isBlank()) {
            req.setAttribute("sid", sid);
        }
        chain.doFilter(req, res);
    }
}
