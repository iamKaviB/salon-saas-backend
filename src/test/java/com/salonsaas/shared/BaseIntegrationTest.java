package com.salonsaas.shared;

import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;

/**
 * Integration test base. Chooses database source in priority order:
 *  1. -Dtest.db.url JVM property  → uses that URL (e.g. docker-compose Postgres)
 *  2. Otherwise                   → starts a PostgreSQL Testcontainers container
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {"spring.profiles.active=dev,test"})
public abstract class BaseIntegrationTest {

    private static final PostgreSQLContainer<?> POSTGRES;

    static {
        String externalUrl = System.getProperty("test.db.url");
        if (externalUrl == null) {
            POSTGRES = new PostgreSQLContainer<>("postgres:16-alpine")
                    .withDatabaseName("salon_saas_test")
                    .withUsername("salon_app")
                    .withPassword("changeme");
            POSTGRES.start();
        } else {
            POSTGRES = null;
        }
    }

    @LocalServerPort
    protected int port;

    @DynamicPropertySource
    static void configureProperties(DynamicPropertyRegistry registry) {
        String externalUrl = System.getProperty("test.db.url");
        if (externalUrl != null) {
            registry.add("spring.datasource.url", () -> externalUrl);
            registry.add("spring.datasource.username",
                    () -> System.getProperty("test.db.username", "salon_app"));
            registry.add("spring.datasource.password",
                    () -> System.getProperty("test.db.password", "changeme"));
        } else {
            registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
            registry.add("spring.datasource.username", POSTGRES::getUsername);
            registry.add("spring.datasource.password", POSTGRES::getPassword);
        }
        registry.add("app.jwt.private-key-path", () -> "./keys/private.pem");
        registry.add("app.jwt.public-key-path", () -> "./keys/public.pem");
    }

    protected String baseUrl() {
        return "http://localhost:" + port;
    }
}
