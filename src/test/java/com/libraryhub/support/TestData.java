package com.libraryhub.support;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Unique test data. The pipeline's MySQL volume survives between builds, so every record a test
 * creates gets a unique e-mail, ISBN or name; the suite can therefore run again and again
 * against the same database without "already exists" failures.
 */
public final class TestData {

    private TestData() {
    }

    /** e.g. 1212153045-4821: time of day plus a random part, unique across runs. */
    public static String uniqueSuffix() {
        String time = LocalDateTime.now().format(DateTimeFormatter.ofPattern("MMddHHmmss"));
        return time + "-" + ThreadLocalRandom.current().nextInt(1000, 10000);
    }

    public static String uniqueEmail() {
        return "selenium." + uniqueSuffix() + "@test.libraryhub.dev";
    }

    /** A 13-digit ISBN starting with 979, accepted by the application's /^\d{13}$/ rule. */
    public static String uniqueIsbn() {
        long digits = System.currentTimeMillis() % 1_000_000_000L * 10 + ThreadLocalRandom.current().nextInt(10);
        return "979" + String.format("%010d", digits);
    }

    public static final String STRONG_PASSWORD = "Selenium2026";
}
