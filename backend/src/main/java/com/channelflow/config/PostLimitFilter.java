package com.channelflow.config;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.util.HashMap;
import java.util.Map;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

/** Single app only. A full window rejects new keys instead of evicting existing counters. */
final class PostLimitFilter extends OncePerRequestFilter {
    private final Clock clock;
    private final Map<String, Integer> limits;
    private final Map<String, Integer> counts = new HashMap<>();
    private long window;

    PostLimitFilter(Clock clock, int signup, int login, int direct) {
        this.clock = clock;
        limits = Map.of("/api/auth/signup", signup, "/api/auth/login", login, "/api/rooms/direct", direct);
    }

    private synchronized boolean allow(String key, int limit) {
        long minute = clock.instant().getEpochSecond() / 60;
        if (window != minute) {
            counts.clear();
            window = minute;
        }
        int count = counts.getOrDefault(key, 0);
        if (count >= limit || (count == 0 && counts.size() >= 10_000)) return false;
        counts.put(key, count + 1);
        return true;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest req, HttpServletResponse res, FilterChain chain)
            throws ServletException, IOException {
        String path = req.getServletPath();
        if ("POST".equals(req.getMethod()) && limits.containsKey(path)) {
            String actor = req.getRemoteAddr();
            if (path.equals("/api/rooms/direct")) {
                var auth = SecurityContextHolder.getContext().getAuthentication();
                if (auth == null) {
                    res.setStatus(401);
                    return;
                }
                actor = auth.getName();
            }
            if (!allow(path + ":" + actor, limits.get(path))) {
                res.setHeader("Retry-After", Long.toString(60 - clock.instant().getEpochSecond() % 60));
                res.setStatus(429);
                return;
            }
            if (path.equals("/api/auth/login")) {
                String password = req.getParameter("password");
                if (password == null || password.getBytes(StandardCharsets.UTF_8).length > 72) {
                    res.setStatus(401);
                    return;
                }
            }
        }
        chain.doFilter(req, res);
    }
}
