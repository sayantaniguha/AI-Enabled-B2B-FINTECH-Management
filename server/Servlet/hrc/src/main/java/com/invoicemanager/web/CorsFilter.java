package com.invoicemanager.web;

import com.invoicemanager.Config;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebFilter;
import jakarta.servlet.http.HttpFilter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.util.List;

/**
 * Allows the dashboard's origin (CORS_ALLOWED_ORIGINS, default
 * http://localhost:3000) instead of the previous "*" for every site.
 */
@WebFilter("/*")
public class CorsFilter extends HttpFilter {

    private static final long serialVersionUID = 1L;
    private transient List<String> allowedOrigins;

    @Override
    public void init() {
        allowedOrigins = Config.allowedOrigins();
    }

    @Override
    protected void doFilter(HttpServletRequest req, HttpServletResponse resp, FilterChain chain)
            throws IOException, ServletException {
        String origin = req.getHeader("Origin");
        if (origin != null && allowedOrigins.contains(origin)) {
            resp.setHeader("Access-Control-Allow-Origin", origin);
            resp.setHeader("Access-Control-Allow-Methods", "GET, POST, OPTIONS");
            resp.setHeader("Access-Control-Allow-Headers", "Content-Type");
            resp.setHeader("Access-Control-Max-Age", "3600");
        }
        resp.addHeader("Vary", "Origin");

        if ("OPTIONS".equals(req.getMethod())) {
            resp.setStatus(HttpServletResponse.SC_NO_CONTENT);
            return;
        }
        chain.doFilter(req, resp);
    }
}
