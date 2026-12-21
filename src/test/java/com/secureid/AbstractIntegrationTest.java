package com.secureid;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.resttestclient.TestRestTemplate;
import org.springframework.boot.resttestclient.autoconfigure.AutoConfigureTestRestTemplate;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.DockerClientFactory;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.util.Map;
import java.util.UUID;

/**
 * Starts the real app against a throwaway Postgres (skipped when Docker is not running).
 * All secrets here are random per run: nothing secret is stored in the repository.
 */
@Testcontainers(disabledWithoutDocker = true)
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureTestRestTemplate
abstract class AbstractIntegrationTest {

    static final String ADMIN_USER = "test-admin";
    static final String ADMIN_PASSWORD = "Adm-" + UUID.randomUUID();
    static final String OFFICER_PASSWORD = "Off-" + UUID.randomUUID();
    static final String JWT_SECRET = "test-secret-" + UUID.randomUUID() + UUID.randomUUID();

    // One container for the whole test run. Spring caches the application context between
    // test classes, so the database it points at must stay up (a per-class container would not).
    static final PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:17-alpine");

    static {
        if (DockerClientFactory.instance().isDockerAvailable()) {
            postgres.start();   // stopped automatically when the test JVM exits
        }
    }

    @DynamicPropertySource
    static void secrets(DynamicPropertyRegistry registry) {
        // Point both the app pool and Flyway at the throwaway database. These override the
        // PGHOST/PGUSER/... placeholders in application.yml, so tests need no environment variables.
        registry.add("spring.datasource.url", postgres::getJdbcUrl);
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password", postgres::getPassword);
        registry.add("spring.flyway.url", postgres::getJdbcUrl);
        registry.add("spring.flyway.user", postgres::getUsername);
        registry.add("spring.flyway.password", postgres::getPassword);
        registry.add("secureid.jwt.secret", () -> JWT_SECRET);
        registry.add("secureid.bootstrap-admin.username", () -> ADMIN_USER);
        registry.add("secureid.bootstrap-admin.password", () -> ADMIN_PASSWORD);
    }

    @Autowired
    protected TestRestTemplate http;

    /** Sends a request; token may be null for "no Authorization header". */
    @SuppressWarnings("rawtypes")
    protected ResponseEntity<Map> call(HttpMethod method, String path, String token, Object body) {
        HttpHeaders headers = new HttpHeaders();
        if (token != null) {
            headers.setBearerAuth(token);
        }
        if (body != null) {
            headers.setContentType(MediaType.APPLICATION_JSON);
        }
        return http.exchange(path, method, new HttpEntity<>(body, headers), Map.class);
    }

    @SuppressWarnings("rawtypes")
    protected ResponseEntity<Map> login(String username, String password) {
        return call(HttpMethod.POST, "/api/auth/login", null, Map.of("username", username, "password", password));
    }

    protected String tokenFor(String username, String password) {
        ResponseEntity<Map> response = login(username, password);
        return (String) response.getBody().get("accessToken");
    }

    protected String adminToken() {
        return tokenFor(ADMIN_USER, ADMIN_PASSWORD);
    }

    /** Creates an OFFICER through the API (as the admin) and returns a token for it. */
    protected String officerToken(String username) {
        call(HttpMethod.POST, "/api/staff", adminToken(),
                Map.of("username", username, "password", OFFICER_PASSWORD, "role", "OFFICER"));
        return tokenFor(username, OFFICER_PASSWORD);
    }
}
