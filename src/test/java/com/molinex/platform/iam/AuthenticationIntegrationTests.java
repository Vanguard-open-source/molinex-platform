package com.molinex.platform.iam;

import com.molinex.platform.iam.application.internal.outboundservices.hashing.HashingService;
import com.molinex.platform.iam.domain.model.aggregates.User;
import com.molinex.platform.iam.domain.model.valueobjects.AccountStatus;
import com.molinex.platform.iam.domain.model.valueobjects.EmailAddress;
import com.molinex.platform.iam.domain.model.valueobjects.PasswordHash;
import com.molinex.platform.iam.domain.model.valueobjects.Role;
import com.molinex.platform.iam.domain.model.valueobjects.UserProfile;
import com.molinex.platform.iam.domain.repositories.UserRepository;
import com.molinex.platform.iam.application.commandservices.AuthenticationCommandService;
import com.molinex.platform.iam.infrastructure.tokens.jwt.BearerTokenService;
import com.molinex.platform.iam.interfaces.acl.AuthenticatedPrincipal;
import com.molinex.platform.iam.interfaces.rest.TokensController;
import com.molinex.platform.shared.interfaces.rest.GlobalExceptionHandler;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
import tools.jackson.databind.json.JsonMapper;

import java.nio.charset.StandardCharsets;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "spring.profiles.active=audit",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.datasource.url=jdbc:h2:mem:iam-tests;MODE=MySQL;DB_CLOSE_DELAY=-1",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "JWT_SECRET=" + AuthenticationIntegrationTests.TEST_SECRET
})
class AuthenticationIntegrationTests extends com.molinex.platform.shared.MillScopedIntegrationTest {
    static final String TEST_SECRET = "test-signing-key-only-used-by-authentication-integration-tests";
    private static final String PASSWORD = "correct-password";

    @Autowired
    UserRepository users;

    @Autowired
    HashingService hashing;

    private MockMvc mvc;

    @BeforeEach
    void setUp(@Autowired WebApplicationContext context) {
        mvc = com.molinex.platform.shared.SecurityTestRequests.anonymous(context);
    }

    @Test
    void authenticatesActiveAccountAndSignsToken() throws Exception {
        var user = account(AccountStatus.ACTIVE);
        var response = login(user.getEmail().value(), PASSWORD)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.role").value("operator"))
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andReturn().getResponse();
        var token = JsonMapper.builder().build().readTree(response.getContentAsString()).get("token").asText();
        var key = Keys.hmacShaKeyFor(TEST_SECRET.getBytes(StandardCharsets.UTF_8));
        var claims = Jwts.parser().verifyWith(key).build().parseSignedClaims(token).getPayload();
        assertEquals(user.getId().value().toString(), claims.getSubject());
        assertEquals("operator", claims.get("role"));
    }

    @Test
    void rejectsIncorrectPasswordUnknownEmailAndUnavailableAccounts() throws Exception {
        assertRejected(login(account(AccountStatus.ACTIVE).getEmail().value(), "wrong"));
        assertRejected(login("missing@example.com", PASSWORD));
        assertRejected(login(account(AccountStatus.INACTIVE).getEmail().value(), PASSWORD));
        assertRejected(login(account(AccountStatus.LOCKED).getEmail().value(), PASSWORD));
    }

    @Test
    void localizesAuthenticationErrorsAndDefaultsToEnglishForUnsupportedLanguages() throws Exception {
        for (var example : java.util.Map.of("es-PE", "Credenciales incorrectas",
                "en", "Invalid credentials", "fr", "Invalid credentials").entrySet()) {
            mvc.perform(post("/api/v1/tokens").contentType(MediaType.APPLICATION_JSON)
                            .header("Accept-Language", example.getKey())
                            .content("""
                                    {"email":"missing@example.test","password":"test-password"}
                                    """))
                    .andExpect(status().isUnauthorized())
                    .andExpect(jsonPath("$.code").value("AUTHENTICATION_ERROR"))
                    .andExpect(jsonPath("$.detail").value(example.getValue()));
        }
    }

    @Test
    void rejectsMissingPassword() throws Exception {
        login("ana@example.com", "").andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.token").doesNotExist());
    }

    @Test
    void documentsCurrentTokenResponsesWithTheSharedProblemSchema() throws Exception {
        var operation = "$.paths['/api/v1/tokens'].post";
        var responses = operation + ".responses";
        var schema = ".content['application/problem+json'].schema['$ref']";
        mvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath(operation + ".parameters[?(@.name == 'Accept-Language')].in")
                        .value(org.hamcrest.Matchers.hasItem("header")))
                .andExpect(jsonPath(responses + "['201']").exists())
                .andExpect(jsonPath(responses + "['400']" + schema).value("#/components/schemas/ApiProblemResource"))
                .andExpect(jsonPath(responses + "['401']" + schema).value("#/components/schemas/ApiProblemResource"))
                .andExpect(jsonPath(responses + "['500']" + schema).value("#/components/schemas/ApiProblemResource"))
                .andExpect(jsonPath(responses + "['503']" + schema).value("#/components/schemas/ApiProblemResource"));
    }

    @Test
    void missingSigningKeyReturns503InsteadOf500() throws Exception {
        var tokenService = new BearerTokenService("", 1);
        AuthenticationCommandService commands = command -> {
            tokenService.issue(new AuthenticatedPrincipal(1, 1L, "operator"));
            throw new AssertionError("A missing signing key must prevent token issuance");
        };
        var standalone = MockMvcBuilders.standaloneSetup(new TokensController(commands))
                .setControllerAdvice(new GlobalExceptionHandler()).build();

        standalone.perform(post("/api/v1/tokens").contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"ana@example.test","password":"test-password"}
                                """))
                .andExpect(status().isServiceUnavailable())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(503))
                .andExpect(jsonPath("$.code").value("HTTP_503"))
                .andExpect(jsonPath("$.token").doesNotExist());
    }

    private User account(AccountStatus status) {
        return users.save(new User(null, new EmailAddress(UUID.randomUUID() + "@example.com"),
                new PasswordHash(hashing.encode(PASSWORD)), new UserProfile("Ana"), fixtureMembership(Role.OPERATOR), status));
    }

    private ResultActions login(String email, String password) throws Exception {
        return mvc.perform(post("/api/v1/tokens").contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"email":"%s","password":"%s"}
                        """.formatted(email, password)));
    }

    private void assertRejected(ResultActions result) throws Exception {
        result.andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.detail").value("Invalid credentials"))
                .andExpect(jsonPath("$.token").doesNotExist());
    }
}
