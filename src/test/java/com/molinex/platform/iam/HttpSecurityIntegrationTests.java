package com.molinex.platform.iam;

import com.molinex.platform.iam.application.internal.outboundservices.hashing.HashingService;
import com.molinex.platform.iam.application.internal.outboundservices.tokens.TokenService;
import com.molinex.platform.iam.domain.model.aggregates.User;
import com.molinex.platform.iam.domain.model.valueobjects.*;
import com.molinex.platform.iam.domain.repositories.UserRepository;
import com.molinex.platform.iam.interfaces.acl.AuthenticatedPrincipal;
import com.molinex.platform.shared.SecurityTestRequests;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.http.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.test.web.servlet.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.context.WebApplicationContext;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = {

    "spring.profiles.active=audit",
    "spring.datasource.url=jdbc:h2:mem:http-security;MODE=MySQL;DB_CLOSE_DELAY=-1",
    "spring.datasource.username=sa", "spring.datasource.password=",
    "spring.jpa.hibernate.ddl-auto=create-drop", "spring.jpa.show-sql=false", "spring.jpa.open-in-view=false",
    "JWT_SECRET=" + SecurityTestRequests.TEST_SECRET,
    "molinex.notifications.url="
})
@Import(HttpSecurityIntegrationTests.ProbeConfiguration.class)
class HttpSecurityIntegrationTests extends com.molinex.platform.shared.MillScopedIntegrationTest {
    @Autowired WebApplicationContext context;
    @Autowired UserRepository users;
    @Autowired HashingService hashing;
    @Autowired TokenService tokens;
    @Autowired JdbcTemplate jdbc;
    private MockMvc mvc;

    @BeforeEach
    void setUp() { mvc = SecurityTestRequests.anonymous(context); }

    @Test
    void anonymousOperationalAndReportingRequestsReceive401BeforeControllerExecution() throws Exception {
        for (var path : List.of("/api/v1/machines", "/api/v1/production-records",
                "/api/v1/quality-results", "/api/v1/operational-readings", "/api/v1/alerts",
                "/api/v1/reports/summary?start=2026-11-01&end=2026-11-30")) {
            mvc.perform(get(path)).andExpect(status().isUnauthorized())
                    .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                    .andExpect(header().string("WWW-Authenticate", "Bearer"))
                    .andExpect(jsonPath("$.code").value("AUTHENTICATION_REQUIRED"));
        }
        long before = jdbc.queryForObject("select count(*) from machines", Long.class);
        mvc.perform(post("/api/v1/machines").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isUnauthorized());
        assertEquals(before, jdbc.queryForObject("select count(*) from machines", Long.class));
    }

    @Test
    void securityFailuresAreLocalizedEvenThoughFiltersRunBeforeMvc() throws Exception {
        mvc.perform(get("/api/v1/machines").header("Accept-Language", "es-PE"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.title").value("Unauthorized"))
                .andExpect(jsonPath("$.detail").value("Se requiere un token Bearer válido."));
        mvc.perform(get("/api/v1/machines").header("Accept-Language", "fr"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.title").value("Unauthorized"))
                .andExpect(jsonPath("$.detail").value("A valid bearer token is required."));
    }

    @Test
    void activeAccountCanReadAndWriteUsingTheIssuedTokenWithoutCreatingASession() throws Exception {
        var user = account(Role.TECHNICIAN);
        var token = token(user);
        var result = mvc.perform(get("/api/v1/machines").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk()).andReturn();
        assertNull(result.getRequest().getSession(false));
        assertNull(result.getResponse().getCookie("JSESSIONID"));
        mvc.perform(post("/api/v1/machines").header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON).content("""
                        {"code":"%s","name":"Husker","model":"H-200","status":"OPERATIONAL","statusChangedAt":"2026-11-27T09:00:00Z"}
                        """.formatted(UUID.randomUUID())))
                .andExpect(status().isCreated());
        mvc.perform(get("/api/v1/machines")).andExpect(status().isUnauthorized());
    }

    @Test
    void rejectsInvalidExpiredTamperedUnsignedAndWrongKeyTokens() throws Exception {
        var user = account(Role.OPERATOR);
        var now = Instant.now();
        var valid = token(user);
        var pieces = valid.split("\\.");
        var altered = pieces[0] + "." + (pieces[1].charAt(0) == 'a' ? "b" : "a") + pieces[1].substring(1) + "." + pieces[2];
        var expired = signed(user.getId().value().toString(), "operator", now.minusSeconds(120), now.minusSeconds(60), SecurityTestRequests.TEST_SECRET);
        var otherKey = signed(user.getId().value().toString(), "operator", now, now.plusSeconds(60),
                "another-public-test-key-that-is-different-and-is-long-enough");
        var unsigned = Jwts.builder().subject(user.getId().value().toString()).claim("role", "operator")
                .issuedAt(Date.from(now)).expiration(Date.from(now.plusSeconds(60))).compact();
        for (var candidate : List.of("malformed", expired, altered, otherKey, unsigned)) {
            mvc.perform(get("/api/v1/machines").header("Authorization", "Bearer " + candidate))
                    .andExpect(status().isUnauthorized());
        }
        for (var header : List.of("Bearer ", "Basic abc", valid)) {
            mvc.perform(get("/api/v1/machines").header("Authorization", header))
                    .andExpect(status().isUnauthorized());
        }
    }

    @Test
    void signedTokensStillRequireValidClaimsAndAnExistingAccount() throws Exception {
        var now = Instant.now();
        for (var subject : List.of("0", "-1", "not-an-id", "2147483647")) {
            mvc.perform(get("/api/v1/machines").header("Authorization", "Bearer " +
                            signed(subject, "operator", now, now.plusSeconds(60), SecurityTestRequests.TEST_SECRET)))
                    .andExpect(status().isUnauthorized());
        }
        var user = account(Role.OPERATOR);
        var noExpiration = Jwts.builder().subject(user.getId().value().toString()).claim("role", "operator")
                .issuedAt(Date.from(now)).signWith(Keys.hmacShaKeyFor(SecurityTestRequests.TEST_SECRET.getBytes(StandardCharsets.UTF_8))).compact();
        mvc.perform(get("/api/v1/machines").header("Authorization", "Bearer " + noExpiration))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void deactivationOrDeletionOfAnAccountInvalidatesItsAccessImmediately() throws Exception {
        var user = account(Role.OPERATOR);
        var token = token(user);
        for (var state : List.of("INACTIVE", "LOCKED")) {
            jdbc.update("update users set status=? where id=?", state, user.getId().value());
            mvc.perform(get("/api/v1/machines").header("Authorization", "Bearer " + token))
                    .andExpect(status().isUnauthorized());
        }
        jdbc.update("delete from user_memberships where user_id=?", user.getId().value());
        jdbc.update("delete from users where id=?", user.getId().value());
        mvc.perform(get("/api/v1/machines").header("Authorization", "Bearer " + token))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void publicLoginCommercialInquiryAndDocumentationRemainAccessible() throws Exception {
        var user = account(Role.OPERATOR);
        mvc.perform(post("/api/v1/tokens").contentType(MediaType.APPLICATION_JSON).content("""
                        {"email":"%s","password":"integration-password"}
                        """.formatted(user.getEmail().value())))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.token").isNotEmpty());
        mvc.perform(post("/api/v1/commercial-inquiries").contentType(MediaType.APPLICATION_JSON).content("""
                        {"fullName":"Ana Perez","email":"ana@example.test","companyName":"Agro Norte","message":"Please send Molinex information"}
                        """))
                .andExpect(status().isCreated());
        mvc.perform(get("/v3/api-docs")).andExpect(status().isOk());
        mvc.perform(get("/swagger-ui/index.html")).andExpect(status().isOk());
    }

    @Test
    void corsPreflightDoesNotRequireAuthentication() throws Exception {
        mvc.perform(options("/api/v1/machines").header("Origin", "http://localhost:4200")
                        .header("Access-Control-Request-Method", "POST")
                        .header("Access-Control-Request-Headers", "authorization,content-type"))
                .andExpect(status().isOk())
                .andExpect(header().exists("Access-Control-Allow-Origin"));
    }

    @Test
    void authoritiesComeFromTheCurrentAccountAndMethodSecurityReturns403() throws Exception {
        var user = account(Role.OPERATOR);
        var token = token(user);
        mvc.perform(get("/security-test/administrator").header("Authorization", "Bearer " + token)
                        .header("Accept-Language", "es"))
                .andExpect(status().isForbidden()).andExpect(jsonPath("$.code").value("AUTHORIZATION_ERROR"));
        jdbc.update("update user_memberships set role='ADMINISTRATOR' where user_id=? and mill_id=?", user.getId().value(), fixtureMillId());
        mvc.perform(get("/security-test/administrator").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());
    }

    @Test
    void swaggerExposesBearerAuthenticationAnd401OnlyForProtectedOperations() throws Exception {
        var result = mvc.perform(get("/v3/api-docs")).andExpect(status().isOk())
                .andExpect(jsonPath("$.components.securitySchemes.bearerAuth.scheme").value("bearer"))
                .andExpect(jsonPath("$.paths['/api/v1/machines'].get.security[0].bearerAuth").isArray())
                .andExpect(jsonPath("$.paths['/api/v1/machines'].get.responses['401']").exists())
                .andReturn();
        var document = tools.jackson.databind.json.JsonMapper.builder().build().readTree(result.getResponse().getContentAsString());
        for (var path : List.of("/api/v1/tokens", "/api/v1/commercial-inquiries", "/api/v1/registrations")) {
            var requirements = document.path("paths").path(path).path("post").path("security");
            assertTrue(requirements.isMissingNode() || (requirements.isArray() && requirements.isEmpty()));
        }
    }
    private User account(Role role) {
        return users.save(new User(null, new EmailAddress(UUID.randomUUID() + "@example.test"),
                new PasswordHash(hashing.encode("integration-password")), new UserProfile("Test user"),
                fixtureMembership(role), AccountStatus.ACTIVE));
    }

    private String token(User user) {
        return tokens.issue(new AuthenticatedPrincipal(user.getId().value(), fixtureMillId(), user.roleIn(new MillId(fixtureMillId())).orElseThrow().value()));
    }

    private String signed(String subject, String role, Instant issuedAt, Instant expiration, String secret) {
        return Jwts.builder().subject(subject).claim("role", role).claim("millId", fixtureMillId()).issuedAt(Date.from(issuedAt))
                .expiration(Date.from(expiration)).signWith(Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8))).compact();
    }

    @TestConfiguration(proxyBeanMethods = false)
    static class ProbeConfiguration {
        @Bean ProbeController probeController() { return new ProbeController(); }
    }

    @org.springframework.boot.test.context.TestComponent
    @RestController
    public static class ProbeController {
        @GetMapping("/security-test/administrator")
        @PreAuthorize("hasRole('ADMINISTRATOR')")
        public Map<String, Boolean> administrator() { return Map.of("allowed", true); }
    }
}
