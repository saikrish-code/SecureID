package com.secureid;

import com.nimbusds.jose.jwk.source.ImmutableSecret;
import com.secureid.model.AuditAction;
import com.secureid.model.AuditLog;
import com.secureid.model.StaffUser;
import com.secureid.repository.AuditLogRepository;
import com.secureid.repository.StaffUserRepository;
import com.secureid.security.JwtProperties;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;

import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Proves the access rules: no token = 401, wrong role = 403, right role = allowed. */
@SuppressWarnings({"rawtypes", "unchecked"})
class SecurityIntegrationTest extends AbstractIntegrationTest {

    @Autowired
    JwtEncoder jwtEncoder;
    @Autowired
    JwtProperties jwtProperties;
    @Autowired
    AuditLogRepository auditLogs;
    @Autowired
    StaffUserRepository staff;

    /** Every protected endpoint: method, path, body (body is irrelevant, security runs first). */
    static Stream<Arguments> protectedEndpoints() {
        Map<String, String> body = Map.of();
        return Stream.of(
                Arguments.of(HttpMethod.POST, "/api/citizens", body),
                Arguments.of(HttpMethod.GET, "/api/citizens/1", null),
                Arguments.of(HttpMethod.POST, "/api/citizens/1/documents", body),
                Arguments.of(HttpMethod.GET, "/api/documents/PP1234567/verify", null),
                Arguments.of(HttpMethod.POST, "/api/documents/PP1234567/revoke", null),
                Arguments.of(HttpMethod.POST, "/api/staff", body),
                Arguments.of(HttpMethod.GET, "/api/audit-logs", null),
                Arguments.of(HttpMethod.GET, "/api/does-not-exist", null));
    }

    /** Endpoints an OFFICER must NOT reach. */
    static Stream<Arguments> adminOnlyEndpoints() {
        Map<String, String> body = Map.of();
        return Stream.of(
                Arguments.of(HttpMethod.POST, "/api/documents/PP1234567/revoke", null),
                Arguments.of(HttpMethod.POST, "/api/staff", body),
                Arguments.of(HttpMethod.GET, "/api/audit-logs", null));
    }

    private String uniqueName(String prefix) {
        return prefix + "-" + UUID.randomUUID().toString().substring(0, 8);
    }

    private void assertErrorShape(ResponseEntity<Map> response, HttpStatus expected) {
        assertEquals(expected, response.getStatusCode());
        Map<String, Object> body = response.getBody();
        assertEquals(expected.value(), body.get("status"));
        assertTrue(body.keySet().containsAll(List.of("timestamp", "status", "error", "message", "path", "fieldErrors")));
    }

    // ---------- 401: no or bad token ----------

    @ParameterizedTest
    @MethodSource("protectedEndpoints")
    void withoutTokenReturns401(HttpMethod method, String path, Object body) {
        assertErrorShape(call(method, path, null, body), HttpStatus.UNAUTHORIZED);
    }

    @ParameterizedTest
    @MethodSource("protectedEndpoints")
    void garbageTokenReturns401(HttpMethod method, String path, Object body) {
        assertErrorShape(call(method, path, "not.a.jwt", body), HttpStatus.UNAUTHORIZED);
    }

    @Test
    void tamperedTokenReturns401() {
        String token = adminToken();
        String tampered = token.substring(0, token.length() - 3) + (token.endsWith("AAA") ? "BBB" : "AAA");
        assertErrorShape(call(HttpMethod.GET, "/api/audit-logs", tampered, null), HttpStatus.UNAUTHORIZED);
    }

    @Test
    void expiredTokenReturns401() {
        String expired = signedToken(jwtEncoder, ADMIN_USER, "ROLE_ADMIN", Instant.now().minusSeconds(3600),
                Instant.now().minusSeconds(1800));
        assertErrorShape(call(HttpMethod.GET, "/api/audit-logs", expired, null), HttpStatus.UNAUTHORIZED);
    }

    @Test
    void tokenSignedWithAnotherKeyReturns401() {
        JwtEncoder attacker = new NimbusJwtEncoder(new ImmutableSecret<>(
                new SecretKeySpec("attacker-key-attacker-key-attacker-key".getBytes(StandardCharsets.UTF_8), "HmacSHA256")));
        String forged = signedToken(attacker, ADMIN_USER, "ROLE_ADMIN", Instant.now(), Instant.now().plusSeconds(600));
        assertErrorShape(call(HttpMethod.GET, "/api/audit-logs", forged, null), HttpStatus.UNAUTHORIZED);
    }

    @Test
    void tokenFromAnotherIssuerReturns401() {
        JwtClaimsSet claims = JwtClaimsSet.builder().issuer("someone-else").subject(ADMIN_USER)
                .issuedAt(Instant.now()).expiresAt(Instant.now().plusSeconds(600)).claim("roles", List.of("ROLE_ADMIN")).build();
        String token = jwtEncoder.encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), claims)).getTokenValue();
        assertErrorShape(call(HttpMethod.GET, "/api/audit-logs", token, null), HttpStatus.UNAUTHORIZED);
    }

    private String signedToken(JwtEncoder encoder, String subject, String role, Instant issuedAt, Instant expiresAt) {
        JwtClaimsSet claims = JwtClaimsSet.builder().issuer(jwtProperties.issuer()).subject(subject)
                .issuedAt(issuedAt).expiresAt(expiresAt).claim("roles", List.of(role)).build();
        return encoder.encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), claims)).getTokenValue();
    }

    // ---------- 403: valid token, wrong role ----------

    @ParameterizedTest
    @MethodSource("adminOnlyEndpoints")
    void officerGets403OnAdminOnlyEndpoints(HttpMethod method, String path, Object body) {
        String officer = officerToken(uniqueName("officer"));
        assertErrorShape(call(method, path, officer, body), HttpStatus.FORBIDDEN);
    }

    @Test
    void officerCanRegisterIssueAndVerify() {
        String officer = officerToken(uniqueName("officer"));
        ResponseEntity<Map> citizen = call(HttpMethod.POST, "/api/citizens", officer,
                Map.of("fullName", "Officer Made", "dateOfBirth", "1985-05-05", "email", uniqueName("om") + "@example.com"));
        assertEquals(HttpStatus.CREATED, citizen.getStatusCode());

        LocalDateRange range = LocalDateRange.recent();
        String number = "PP" + (1000000 + (int) (Math.random() * 8999999));
        ResponseEntity<Map> issued = call(HttpMethod.POST, "/api/citizens/" + citizen.getBody().get("id") + "/documents", officer,
                Map.of("type", "PASSPORT", "documentNumber", number, "issueDate", range.issue(), "expiryDate", range.expiry()));
        assertEquals(HttpStatus.CREATED, issued.getStatusCode());

        ResponseEntity<Map> verified = call(HttpMethod.GET, "/api/documents/" + number + "/verify", officer, null);
        assertEquals(HttpStatus.OK, verified.getStatusCode());
        assertEquals(true, verified.getBody().get("valid"));
    }

    @Test
    void adminCanReachAdminOnlyEndpoints() {
        String admin = adminToken();
        assertEquals(HttpStatus.OK, call(HttpMethod.GET, "/api/audit-logs", admin, null).getStatusCode());
        assertEquals(HttpStatus.CREATED, call(HttpMethod.POST, "/api/staff", admin,
                Map.of("username", uniqueName("new"), "password", OFFICER_PASSWORD, "role", "OFFICER")).getStatusCode());
        // revoke of a missing document is 404 (not 403): the admin got past the security rule
        assertEquals(HttpStatus.NOT_FOUND, call(HttpMethod.POST, "/api/documents/PP0000000/revoke", admin, null).getStatusCode());
    }

    // ---------- public health check ----------

    @Test
    void healthIsPublicAndExposesNothingElse() {
        ResponseEntity<Map> response = call(HttpMethod.GET, "/health", null, null);
        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertEquals(Map.of("status", "UP"), response.getBody());
    }

    @Test
    void healthOnlyAllowsGet() {
        assertEquals(HttpStatus.UNAUTHORIZED, call(HttpMethod.POST, "/health", null, Map.of()).getStatusCode());
    }

    // ---------- login ----------

    @Test
    void loginReturnsShortLivedBearerToken() {
        ResponseEntity<Map> response = login(ADMIN_USER, ADMIN_PASSWORD);
        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertEquals("Bearer", response.getBody().get("tokenType"));
        assertEquals(900, ((Number) response.getBody().get("expiresInSeconds")).intValue());
        assertTrue(((String) response.getBody().get("accessToken")).split("\\.").length == 3);
    }

    @Test
    void wrongPasswordAndUnknownUserGetTheSame401() {
        ResponseEntity<Map> wrongPassword = login(ADMIN_USER, "definitely-wrong-password");
        ResponseEntity<Map> unknownUser = login("nobody-" + UUID.randomUUID(), "definitely-wrong-password");
        assertErrorShape(wrongPassword, HttpStatus.UNAUTHORIZED);
        assertErrorShape(unknownUser, HttpStatus.UNAUTHORIZED);
        assertEquals(wrongPassword.getBody().get("message"), unknownUser.getBody().get("message"));
    }

    @Test
    void loginIsCaseInsensitiveForUsername() {
        assertEquals(HttpStatus.OK, login(ADMIN_USER.toUpperCase(), ADMIN_PASSWORD).getStatusCode());
    }

    @Test
    void blankLoginFieldsReturn400() {
        ResponseEntity<Map> response = login("", "");
        assertErrorShape(response, HttpStatus.BAD_REQUEST);
    }

    // ---------- staff, passwords, audit ----------

    @Test
    void passwordsAreStoredAsBCryptHashes() {
        String name = uniqueName("hash");
        officerToken(name);
        StaffUser saved = staff.findByUsername(name).orElseThrow();
        assertTrue(saved.getPasswordHash().startsWith("$2"), "expected a BCrypt hash");
        assertNotEquals(OFFICER_PASSWORD, saved.getPasswordHash());
    }

    @Test
    void creatingStaffValidatesInputAndRejectsDuplicates() {
        String admin = adminToken();
        String name = uniqueName("dup");
        Map<String, String> request = Map.of("username", name, "password", OFFICER_PASSWORD, "role", "OFFICER");
        assertEquals(HttpStatus.CREATED, call(HttpMethod.POST, "/api/staff", admin, request).getStatusCode());
        assertEquals(HttpStatus.CONFLICT, call(HttpMethod.POST, "/api/staff", admin, request).getStatusCode());
        assertErrorShape(call(HttpMethod.POST, "/api/staff", admin,
                Map.of("username", "x", "password", "short", "role", "OFFICER")), HttpStatus.BAD_REQUEST);
        // the response never contains a password
        ResponseEntity<Map> created = call(HttpMethod.POST, "/api/staff", admin,
                Map.of("username", uniqueName("np"), "password", OFFICER_PASSWORD, "role", "ADMIN"));
        assertTrue(created.getBody().keySet().stream().noneMatch(k -> k.toString().toLowerCase().contains("password")));
    }

    @Test
    void auditLogRecordsTheLoggedInUser() {
        String officerName = uniqueName("auditor");
        String officer = officerToken(officerName);

        ResponseEntity<Map> citizen = call(HttpMethod.POST, "/api/citizens", officer,
                Map.of("fullName", "Audit Subject", "dateOfBirth", "1980-01-01", "email", uniqueName("as") + "@example.com"));
        String citizenId = String.valueOf(citizen.getBody().get("id"));

        List<AuditLog> rows = auditLogs.findAll();
        assertTrue(rows.stream().anyMatch(a -> a.getAction() == AuditAction.REGISTER_CITIZEN
                && a.getEntityId().equals(citizenId) && a.getActor().equals(officerName)),
                "REGISTER_CITIZEN row should name the officer");
        assertTrue(rows.stream().anyMatch(a -> a.getAction() == AuditAction.LOGIN && a.getActor().equals(officerName)));
        assertTrue(rows.stream().anyMatch(a -> a.getAction() == AuditAction.CREATE_STAFF
                && a.getEntityId().equals(officerName) && a.getActor().equals(ADMIN_USER)),
                "CREATE_STAFF row should name the admin who created the officer");
        assertTrue(rows.stream().anyMatch(a -> a.getAction() == AuditAction.CREATE_STAFF
                && a.getEntityId().equals(ADMIN_USER) && a.getActor().equals("system")),
                "the bootstrap admin is created by 'system'");
    }

    @Test
    void auditLogEndpointPagesAndRejectsHugePageSizes() {
        String admin = adminToken();
        ResponseEntity<Map> page = call(HttpMethod.GET, "/api/audit-logs?page=0&size=2", admin, null);
        assertEquals(HttpStatus.OK, page.getStatusCode());
        assertTrue(((List<?>) page.getBody().get("content")).size() <= 2);
        assertEquals(HttpStatus.BAD_REQUEST, call(HttpMethod.GET, "/api/audit-logs?size=1000", admin, null).getStatusCode());
    }

    /** Small helper: a valid issue/expiry pair around today. */
    private record LocalDateRange(String issue, String expiry) {
        static LocalDateRange recent() {
            java.time.LocalDate today = java.time.LocalDate.now();
            return new LocalDateRange(today.minusMonths(1).toString(), today.plusYears(5).toString());
        }
    }
}
