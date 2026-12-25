package com.channelflow.config;

import java.io.IOException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.dao.DataAccessException;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

/** Must wrap Spring Session: Redis can fail before MVC or while saving a session. */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 1)
class ApiBoundary extends OncePerRequestFilter {
    @Override
    protected void doFilterInternal(HttpServletRequest req, HttpServletResponse res, FilterChain chain)
            throws ServletException, IOException {
        String origin = req.getHeader("Origin");
        if (origin != null && !"http://127.0.0.1:5173".equals(origin)) {
            res.setStatus(403);
            return;
        }
        if (!req.getRequestURI().startsWith("/api/")) {
            res.setStatus(404);
            return;
        }
        try {
            chain.doFilter(req, res);
        } catch (DataAccessException | ServletException ex) {
            Throwable cause = ex;
            while (!(cause instanceof DataAccessException) && cause.getCause() != null) {
                cause = cause.getCause();
            }
            if (!(cause instanceof DataAccessException) || res.isCommitted()) throw ex;
            logger.warn("Session storage unavailable");
            res.reset();
            res.setHeader("Cache-Control", "no-store");
            res.setHeader("Retry-After", "3");
            res.setStatus(503);
        }
    }
}
