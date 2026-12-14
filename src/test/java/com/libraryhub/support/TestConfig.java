package com.libraryhub.support;

import java.time.Duration;

/**
 * Run-time settings. Each value is read from a JVM system property first (-DBASE_URL=...),
 * then from an environment variable of the same name, then falls back to a default, so the same
 * suite runs on a laptop, in Docker and in the Jenkins pipeline without code changes.
 */
public final class TestConfig {

    /** Root URL of the LibraryHub deployment under test, without a trailing slash. */
    public static final String BASE_URL = setting("BASE_URL", "http://localhost:8081").replaceAll("/+$", "");

    /** Headless Chrome is mandatory on the EC2 / Jenkins agent; set HEADLESS=false to watch locally. */
    public static final boolean HEADLESS = Boolean.parseBoolean(setting("HEADLESS", "true"));

    /** Longest time an explicit wait polls for a page or element. */
    public static final Duration TIMEOUT = Duration.ofSeconds(Long.parseLong(setting("TIMEOUT_SECONDS", "15")));

    /** Demo accounts created by the application's seed data (app/db/migrate.js). */
    public static final String ADMIN_EMAIL = setting("ADMIN_EMAIL", "admin@library.com");
    public static final String ADMIN_PASSWORD = setting("ADMIN_PASSWORD", "Admin@123");
    public static final String MEMBER_EMAIL = setting("MEMBER_EMAIL", "member@library.com");
    public static final String MEMBER_PASSWORD = setting("MEMBER_PASSWORD", "Member@123");

    private TestConfig() {
    }

    private static String setting(String name, String fallback) {
        String value = System.getProperty(name);
        if (value == null || value.isBlank()) value = System.getenv(name);
        return value == null || value.isBlank() ? fallback : value.trim();
    }
}
