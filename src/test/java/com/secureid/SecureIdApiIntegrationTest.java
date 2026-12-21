package com.secureid;

import com.secureid.repository.AuditLogRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.resttestclient.TestRestTemplate;
import org.springframework.boot.resttestclient.autoconfigure.AutoConfigureTestRestTemplate;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.time.LocalDate;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Runs the real app against a throwaway Postgres. Skipped automatically when Docker is not running. */
@Testcontainers(disabledWithoutDocker = true)
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureTestRestTemplate
class SecureIdApiIntegrationTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:17-alpine");

    @Autowired
    TestRestTemplate http;

    @Autowired
    AuditLogRepository auditLogs;

    @SuppressWarnings("unchecked")
    private Map<String, Object> body(ResponseEntity<Map> response) {
        return (Map<String, Object>) response.getBody();
    }

    @Test
    void fullLifecycleIsAuditedAndErrorsHaveOneShape() {
        long auditBefore = auditLogs.count();

        // register
        ResponseEntity<Map> citizen = http.postForEntity("/api/citizens",
                Map.of("fullName", "Test Person", "dateOfBirth", "1990-01-01", "email", "test.person@example.com"), Map.class);
        assertEquals(HttpStatus.CREATED, citizen.getStatusCode());
        Object id = body(citizen).get("id");

        // duplicate email -> 409
        ResponseEntity<Map> dup = http.postForEntity("/api/citizens",
                Map.of("fullName", "Other", "dateOfBirth", "1991-01-01", "email", "TEST.PERSON@example.com"), Map.class);
        assertEquals(HttpStatus.CONFLICT, dup.getStatusCode());

        // bad input -> 400 with field errors
        ResponseEntity<Map> bad = http.postForEntity("/api/citizens",
                Map.of("fullName", "", "dateOfBirth", "2999-01-01", "email", "nope"), Map.class);
        assertEquals(HttpStatus.BAD_REQUEST, bad.getStatusCode());
        assertEquals(3, ((java.util.List<?>) body(bad).get("fieldErrors")).size());

        // issue passport
        LocalDate today = LocalDate.now();
        Map<String, Object> issue = Map.of("type", "PASSPORT", "documentNumber", "PP7000001",
                "issueDate", today.minusYears(1).toString(), "expiryDate", today.plusYears(5).toString());
        ResponseEntity<Map> issued = http.postForEntity("/api/citizens/" + id + "/documents", issue, Map.class);
        assertEquals(HttpStatus.CREATED, issued.getStatusCode());
        assertEquals("ACTIVE", body(issued).get("status"));

        // same number again -> 409; wrong format -> 400; expired -> 422
        assertEquals(HttpStatus.CONFLICT,
                http.postForEntity("/api/citizens/" + id + "/documents", issue, Map.class).getStatusCode());
        assertEquals(HttpStatus.BAD_REQUEST, http.postForEntity("/api/citizens/" + id + "/documents",
                Map.of("type", "PASSPORT", "documentNumber", "BAD", "issueDate", today.minusYears(1).toString(),
                        "expiryDate", today.plusYears(1).toString()), Map.class).getStatusCode());
        assertEquals(HttpStatus.UNPROCESSABLE_CONTENT, http.postForEntity("/api/citizens/" + id + "/documents",
                Map.of("type", "NATIONAL_ID", "documentNumber", "NID-1000000001", "issueDate", today.minusYears(5).toString(),
                        "expiryDate", today.minusDays(1).toString()), Map.class).getStatusCode());

        // driver's license stores vehicleClass in the shared table
        ResponseEntity<Map> dl = http.postForEntity("/api/citizens/" + id + "/documents",
                Map.of("type", "DRIVERS_LICENSE", "documentNumber", "DL-KA-70000001", "vehicleClass", "B",
                        "issueDate", today.minusYears(1).toString(), "expiryDate", today.plusYears(10).toString()), Map.class);
        assertEquals(HttpStatus.CREATED, dl.getStatusCode());
        assertEquals("B", body(dl).get("vehicleClass"));

        // verify valid
        Map<String, Object> ok = body(http.getForEntity("/api/documents/PP7000001/verify", Map.class));
        assertEquals(true, ok.get("valid"));

        // revoke, then verify says invalid, then revoke again -> 409
        assertEquals(HttpStatus.OK, http.postForEntity("/api/documents/PP7000001/revoke", null, Map.class).getStatusCode());
        Map<String, Object> revoked = body(http.getForEntity("/api/documents/PP7000001/verify", Map.class));
        assertEquals(false, revoked.get("valid"));
        assertEquals(HttpStatus.CONFLICT,
                http.postForEntity("/api/documents/PP7000001/revoke", null, Map.class).getStatusCode());

        // not found -> 404 with the standard error body
        ResponseEntity<Map> missing = http.getForEntity("/api/documents/PP0000000/verify", Map.class);
        assertEquals(HttpStatus.NOT_FOUND, missing.getStatusCode());
        assertTrue(body(missing).keySet().containsAll(java.util.List.of("timestamp", "status", "error", "message", "path", "fieldErrors")));

        // unknown path keeps the same shape instead of a 500
        assertEquals(HttpStatus.NOT_FOUND, http.getForEntity("/api/nothing", Map.class).getStatusCode());

        // audit: register(1) + issue passport(1) + issue DL(1) + verify(2) + revoke(1) = 6 rows.
        // Failed requests (duplicate, invalid, expired, repeated revoke) roll back and add none.
        assertEquals(auditBefore + 6, auditLogs.count());
    }
}
