package com.platform.support;

import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

/**
 * Integration tests use the PostGIS instance from docker-compose
 * ({@code docker compose up -d} in the repo root).
 */
public abstract class AbstractIntegrationTest {

    @DynamicPropertySource
    static void datasource(DynamicPropertyRegistry registry) {
        registry.add(
                "spring.datasource.url",
                () -> envOr("SPRING_DATASOURCE_URL", "jdbc:postgresql://localhost:5432/platform")
        );
        registry.add(
                "spring.datasource.username",
                () -> envOr("SPRING_DATASOURCE_USERNAME", "platform")
        );
        registry.add(
                "spring.datasource.password",
                () -> envOr("SPRING_DATASOURCE_PASSWORD", "change-me-locally")
        );
        registry.add("app.uploads.dir", () -> System.getProperty("java.io.tmpdir") + "/hostely-test-uploads");
    }

    private static String envOr(String key, String fallback) {
        String value = System.getenv(key);
        return value == null || value.isBlank() ? fallback : value;
    }
}
