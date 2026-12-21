package com.secureid;

import com.secureid.repository.AuditLogRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Business behaviour of the API, exercised as ADMIN (who may do everything). */
@SuppressWarnings({"rawtypes", "unchecked"})
class SecureIdApiIntegrationTest extends AbstractIntegrationTest {

    @Autowired
    AuditLogRepository auditLogs;

    private Map<String, Object> body(ResponseEntity<Map> response) {
        return (Map<String, Object>) response.getBody();
    }

    @Test
    void fullLifecycleIsAuditedAndErrorsHaveOneShape() {
        String t = adminToken();
        long auditBefore = auditLogs.count();

        // register
        ResponseEntity<Map> citizen = call(HttpMethod.POST, "/api/citizens", t,
                Map.of("fullName", "Test Person", "dateOfBirth", "1990-01-01", "email", "test.person@example.com"));
        assertEquals(HttpStatus.CREATED, citizen.getStatusCode());
        Object id = body(citizen).get("id");

        // duplicate email -> 409
        assertEquals(HttpStatus.CONFLICT, call(HttpMethod.POST, "/api/citizens", t,
                Map.of("fullName", "Other", "dateOfBirth", "1991-01-01", "email", "TEST.PERSON@example.com")).getStatusCode());

        // bad input -> 400 with field errors
        ResponseEntity<Map> bad = call(HttpMethod.POST, "/api/citizens", t,
                Map.of("fullName", "", "dateOfBirth", "2999-01-01", "email", "nope"));
        assertEquals(HttpStatus.BAD_REQUEST, bad.getStatusCode());
        assertEquals(3, ((List<?>) body(bad).get("fieldErrors")).size());

        // issue passport
        LocalDate today = LocalDate.now();
        Map<String, Object> issue = Map.of("type", "PASSPORT", "documentNumber", "PP7000001",
                "issueDate", today.minusYears(1).toString(), "expiryDate", today.plusYears(5).toString());
        String docs = "/api/citizens/" + id + "/documents";
        ResponseEntity<Map> issued = call(HttpMethod.POST, docs, t, issue);
        assertEquals(HttpStatus.CREATED, issued.getStatusCode());
        assertEquals("ACTIVE", body(issued).get("status"));

        // same number again -> 409; wrong format -> 400; expired -> 422
        assertEquals(HttpStatus.CONFLICT, call(HttpMethod.POST, docs, t, issue).getStatusCode());
        assertEquals(HttpStatus.BAD_REQUEST, call(HttpMethod.POST, docs, t,
                Map.of("type", "PASSPORT", "documentNumber", "BAD", "issueDate", today.minusYears(1).toString(),
                        "expiryDate", today.plusYears(1).toString())).getStatusCode());
        assertEquals(HttpStatus.UNPROCESSABLE_CONTENT, call(HttpMethod.POST, docs, t,
                Map.of("type", "NATIONAL_ID", "documentNumber", "NID-1000000001", "issueDate", today.minusYears(5).toString(),
                        "expiryDate", today.minusDays(1).toString())).getStatusCode());

        // driver's license stores vehicleClass in the shared table
        ResponseEntity<Map> dl = call(HttpMethod.POST, docs, t,
                Map.of("type", "DRIVERS_LICENSE", "documentNumber", "DL-KA-70000001", "vehicleClass", "B",
                        "issueDate", today.minusYears(1).toString(), "expiryDate", today.plusYears(10).toString()));
        assertEquals(HttpStatus.CREATED, dl.getStatusCode());
        assertEquals("B", body(dl).get("vehicleClass"));

        // verify valid
        assertEquals(true, body(call(HttpMethod.GET, "/api/documents/PP7000001/verify", t, null)).get("valid"));

        // revoke, then verify says invalid, then revoke again -> 409
        assertEquals(HttpStatus.OK, call(HttpMethod.POST, "/api/documents/PP7000001/revoke", t, null).getStatusCode());
        assertEquals(false, body(call(HttpMethod.GET, "/api/documents/PP7000001/verify", t, null)).get("valid"));
        assertEquals(HttpStatus.CONFLICT, call(HttpMethod.POST, "/api/documents/PP7000001/revoke", t, null).getStatusCode());

        // not found -> 404 with the standard error body
        ResponseEntity<Map> missing = call(HttpMethod.GET, "/api/documents/PP0000000/verify", t, null);
        assertEquals(HttpStatus.NOT_FOUND, missing.getStatusCode());
        assertTrue(body(missing).keySet().containsAll(List.of("timestamp", "status", "error", "message", "path", "fieldErrors")));

        // unknown path (with a valid token) is closed by the security rules, in the same error shape
        assertEquals(HttpStatus.FORBIDDEN, call(HttpMethod.GET, "/api/nothing", t, null).getStatusCode());

        // audit: register(1) + issue passport(1) + issue DL(1) + verify(2) + revoke(1) = 6 rows.
        // Failed requests (duplicate, invalid, expired, repeated revoke) roll back and add none.
        assertEquals(auditBefore + 6, auditLogs.count());
    }
}
