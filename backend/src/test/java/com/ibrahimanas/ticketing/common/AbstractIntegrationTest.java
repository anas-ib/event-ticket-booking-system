package com.ibrahimanas.ticketing.common;

import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.DockerClientFactory;
import org.testcontainers.containers.PostgreSQLContainer;

/**
 * Base for tests that need a real PostgreSQL.
 *
 * <p>Resolution order: {@code TEST_DB_URL} env var (local PostgreSQL), otherwise a
 * Testcontainers PostgreSQL when Docker is available (CI), otherwise the documented
 * local test database. Never an in-memory database.
 */
@SpringBootTest
public abstract class AbstractIntegrationTest {
    private static PostgreSQLContainer<?> container;

    @DynamicPropertySource
    static void databaseProperties(DynamicPropertyRegistry registry) {
        String envUrl = System.getenv("TEST_DB_URL");
        if (envUrl != null && !envUrl.isBlank()) {
            registry.add("spring.datasource.url", () -> envUrl);
            registry.add("spring.datasource.username",
                    () -> System.getenv().getOrDefault("TEST_DB_USERNAME", "ticketing"));
            registry.add("spring.datasource.password",
                    () -> System.getenv().getOrDefault("TEST_DB_PASSWORD", "ticketing"));
        } else if (DockerClientFactory.instance().isDockerAvailable()) {
            // One shared container for every integration test class: starting a second
            // container for the second Spring context only adds pull/start time and
            // another failure surface in CI. Tests clean all tables in @BeforeEach.
            if (container == null) {
                container = new PostgreSQLContainer<>("postgres:16-alpine");
                container.start();
            }
            registry.add("spring.datasource.url", container::getJdbcUrl);
            registry.add("spring.datasource.username", container::getUsername);
            registry.add("spring.datasource.password", container::getPassword);
        } else {
            registry.add("spring.datasource.url",
                    () -> "jdbc:postgresql://localhost:5432/ticketing_test");
            registry.add("spring.datasource.username", () -> "ticketing");
            registry.add("spring.datasource.password", () -> "ticketing");
        }
        registry.add("app.jwt.secret", () -> "integration-test-secret-at-least-32-chars-long");
        registry.add("app.admin.email", () -> "");
        registry.add("app.admin.password", () -> "");
    }
}
