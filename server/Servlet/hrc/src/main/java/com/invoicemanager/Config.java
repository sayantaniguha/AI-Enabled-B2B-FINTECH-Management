package com.invoicemanager;

import java.util.Arrays;
import java.util.List;

/**
 * Reads settings from JVM system properties first, then environment variables.
 * Nothing secret is hard-coded: set DB_PASSWORD in the environment (or in
 * Tomcat's bin/setenv) rather than in source.
 */
public final class Config {

    private Config() {
    }

    public static String get(String key, String defaultValue) {
        String value = System.getProperty(key);
        if (value == null || value.isBlank()) {
            value = System.getenv(key);
        }
        return (value == null || value.isBlank()) ? defaultValue : value.trim();
    }

    public static List<String> list(String key, String defaultValue) {
        return Arrays.stream(get(key, defaultValue).split(","))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .toList();
    }

    public static String dbUrl() {
        return get("DB_URL", "jdbc:mysql://localhost:3306/b2b_invoices");
    }

    public static String dbUser() {
        return get("DB_USER", "root");
    }

    public static String dbPassword() {
        return get("DB_PASSWORD", "");
    }

    public static List<String> allowedOrigins() {
        return list("CORS_ALLOWED_ORIGINS", "http://localhost:3000");
    }
}
