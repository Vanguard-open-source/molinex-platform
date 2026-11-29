package com.molinex.platform.iam;

import com.jayway.jsonpath.JsonPath;
import com.molinex.platform.iam.application.internal.outboundservices.hashing.HashingService;
import com.molinex.platform.iam.application.internal.outboundservices.tokens.TokenService;
import com.molinex.platform.iam.domain.model.aggregates.User;
import com.molinex.platform.iam.domain.model.valueobjects.*;
import com.molinex.platform.iam.domain.repositories.UserRepository;
import com.molinex.platform.iam.interfaces.acl.AuthenticatedPrincipal;
import com.molinex.platform.shared.SecurityTestRequests;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.context.WebApplicationContext;
import java.util.UUID;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = {
        "spring.profiles.active=audit", "JWT_SECRET=" + SecurityTestRequests.TEST_SECRET,
        "spring.datasource.url=jdbc:h2:mem:user-management;MODE=MySQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.username=sa", "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop", "spring.jpa.show-sql=false",
        "spring.jpa.open-in-view=false"
})
class UserManagementIntegrationTests extends com.molinex.platform.shared.MillScopedIntegrationTest {
    @Autowired WebApplicationContext context;
    @Autowired UserRepository users;
    @Autowired HashingService hashing;
    @Autowired TokenService tokens;
    @Autowired JdbcTemplate jdbc;
    private MockMvc mvc;
    private String administratorToken;

    @BeforeEach
    void setUp() {
        mvc = SecurityTestRequests.anonymous(context);
        administratorToken = token(account(Role.ADMINISTRATOR));
    }

    @Test
    void administratorRegistersStaffWithBcryptAndTheNewAccountCanSignIn() throws Exception {
        String email = UUID.randomUUID() + "@example.test";
        var response = mvc.perform(post("/api/v1/users").header("Authorization", bearer(administratorToken))
                .contentType(MediaType.APPLICATION_JSON).content(registration(email, "OPERATOR")))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.email").value(email))
                .andExpect(jsonPath("$.role").value("OPERATOR"))
                .andExpect(jsonPath("$.status").value("ACTIVE"))
                .andExpect(jsonPath("$.password").doesNotExist())
                .andExpect(jsonPath("$.credential").doesNotExist()).andReturn();
        int id = JsonPath.read(response.getResponse().getContentAsString(), "$.id");
        assertEquals("/api/v1/users/" + id, response.getResponse().getHeader("Location"));
        var stored = users.findById(new UserId(id)).orElseThrow();
        assertNotEquals("StaffOnly123!", stored.getCredential().value());
        assertTrue(hashing.matches("StaffOnly123!", stored.getCredential().value()));
        mvc.perform(post("/api/v1/tokens").contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"" + email + "\",\"password\":\"StaffOnly123!\"}"))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.token").isNotEmpty());
        mvc.perform(get("/api/v1/users/" + id).header("Authorization", bearer(administratorToken)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.fullName").value("Staff member"));
    }

    @Test
    void anonymousAndNonAdministratorsCannotProvisionOrListStaff() throws Exception {
        String email = UUID.randomUUID() + "@example.test";
        mvc.perform(post("/api/v1/users").contentType(MediaType.APPLICATION_JSON)
                .content(registration(email, "ADMINISTRATOR"))).andExpect(status().isUnauthorized());
        for (var role : new Role[]{Role.OPERATOR, Role.TECHNICIAN}) {
            String staffToken = token(account(role));
            mvc.perform(post("/api/v1/users").header("Authorization", bearer(staffToken))
                    .contentType(MediaType.APPLICATION_JSON).content(registration(email, "ADMINISTRATOR")))
                    .andExpect(status().isForbidden()).andExpect(jsonPath("$.code").value("AUTHORIZATION_ERROR"));
            for (String route : new String[]{"/api/v1/users", "/api/v1/roles", "/api/v1/users/2147483647"}) {
                mvc.perform(get(route).header("Authorization", bearer(staffToken))).andExpect(status().isForbidden());
            }
        }
        assertFalse(users.existsByEmail(new EmailAddress(email)));
    }

    @Test
    void duplicateEmailReturnsLocalizedConflictWithoutCreatingAnotherIdentity() throws Exception {
        var account = account(Role.OPERATOR);
        mvc.perform(post("/api/v1/users").header("Authorization", bearer(administratorToken))
                .header("Accept-Language", "es").contentType(MediaType.APPLICATION_JSON)
                .content(registration(account.getEmail().value(), "TECHNICIAN")))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("USER_CONFLICT"))
                .andExpect(jsonPath("$.detail").value("El correo ya está registrado"));
        assertEquals(Role.OPERATOR, users.findById(account.getId()).orElseThrow().roleIn(new MillId(fixtureMillId())).orElseThrow());
        assertEquals(1, jdbc.queryForObject("select count(*) from users where email=?", Integer.class,
                account.getEmail().value()));
    }

    @Test
    void invalidFieldsAndRolesAreRejectedWithoutPartialRegistration() throws Exception {
        String email = UUID.randomUUID() + "@example.test";
        mvc.perform(post("/api/v1/users").header("Authorization", bearer(administratorToken))
                .header("Accept-Language", "es").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.invalidParams").isNotEmpty());
        for (String body : new String[]{
                registration(email, "UNKNOWN"), registration(email, "OPERATOR").replace("Staff member", ""),
                registration(email, "OPERATOR").replace("StaffOnly123!", "é".repeat(37))}) {
            mvc.perform(post("/api/v1/users").header("Authorization", bearer(administratorToken))
                    .contentType(MediaType.APPLICATION_JSON).content(body)).andExpect(status().isBadRequest());
        }
        assertFalse(users.existsByEmail(new EmailAddress(email)));
    }

    @Test
    void eachRoleCanUpdateItsOwnProfileWithoutChangingIdentityOrCredentials() throws Exception {
        for (Role role : Role.values()) {
            var account = account(role);
            String accessToken = token(account);
            String originalHash = account.getCredential().value();
            mvc.perform(put("/api/v1/users/me").header("Authorization", bearer(accessToken))
                    .contentType(MediaType.APPLICATION_JSON).content("{\"fullName\":\"Updated profile\"}"))
                    .andExpect(status().isOk()).andExpect(jsonPath("$.id").value(account.getId().value()))
                    .andExpect(jsonPath("$.fullName").value("Updated profile"))
                    .andExpect(jsonPath("$.role").value(role.name()))
                    .andExpect(jsonPath("$.password").doesNotExist());
            mvc.perform(get("/api/v1/users/me").header("Authorization", bearer(accessToken)))
                    .andExpect(status().isOk()).andExpect(jsonPath("$.fullName").value("Updated profile"));
            var stored = users.findById(account.getId()).orElseThrow();
            assertEquals(originalHash, stored.getCredential().value());
            assertEquals(account.getEmail(), stored.getEmail());
            assertEquals(AccountStatus.ACTIVE, stored.getStatus());
        }
    }

    @Test
    void profileResourceRejectsPrivilegeAndIdentityInjectionAndKeepsPreviousData() throws Exception {
        var account = account(Role.OPERATOR);
        String accessToken = token(account);
        for (String extra : new String[]{"\"role\":\"ADMINISTRATOR\"", "\"id\":2147483647",
                "\"email\":\"other@example.test\"", "\"password\":\"Changed123!\""}) {
            mvc.perform(put("/api/v1/users/me").header("Authorization", bearer(accessToken))
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("{\"fullName\":\"Malicious update\"," + extra + "}"))
                    .andExpect(status().isBadRequest());
        }
        mvc.perform(put("/api/v1/users/me").header("Authorization", bearer(accessToken))
                .contentType(MediaType.APPLICATION_JSON).content("{\"fullName\":\"\"}"))
                .andExpect(status().isBadRequest());
        var stored = users.findById(account.getId()).orElseThrow();
        assertEquals("Existing staff", stored.getProfile().fullName());
        assertEquals(Role.OPERATOR, stored.roleIn(new MillId(fixtureMillId())).orElseThrow());
    }

    @Test
    void administratorRoleChangesTakeEffectWithTheSamePreviouslyIssuedToken() throws Exception {
        var account = account(Role.OPERATOR);
        String staffToken = token(account);
        mvc.perform(get("/api/v1/users").header("Authorization", bearer(staffToken)))
                .andExpect(status().isForbidden());
        mvc.perform(put("/api/v1/users/" + account.getId().value() + "/role")
                .header("Authorization", bearer(administratorToken)).contentType(MediaType.APPLICATION_JSON)
                .content("{\"role\":\"ADMINISTRATOR\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.role").value("ADMINISTRATOR"));
        mvc.perform(get("/api/v1/users").header("Authorization", bearer(staffToken)))
                .andExpect(status().isOk());
        mvc.perform(put("/api/v1/users/" + account.getId().value() + "/role")
                .header("Authorization", bearer(administratorToken)).contentType(MediaType.APPLICATION_JSON)
                .content("{\"role\":\"TECHNICIAN\"}")).andExpect(status().isOk());
        mvc.perform(get("/api/v1/users").header("Authorization", bearer(staffToken)))
                .andExpect(status().isForbidden());
    }

    @Test
    void staffCannotAssignRolesAndInvalidRoleDoesNotOverwriteTheStoredAssignment() throws Exception {
        var account = account(Role.OPERATOR);
        String route = "/api/v1/users/" + account.getId().value() + "/role";
        mvc.perform(put(route).header("Authorization", bearer(token(account)))
                .contentType(MediaType.APPLICATION_JSON).content("{\"role\":\"ADMINISTRATOR\"}"))
                .andExpect(status().isForbidden());
        mvc.perform(put(route).header("Authorization", bearer(administratorToken))
                .contentType(MediaType.APPLICATION_JSON).content("{\"role\":\"ROOT\"}"))
                .andExpect(status().isBadRequest());
        assertEquals(Role.OPERATOR, users.findById(account.getId()).orElseThrow().roleIn(new MillId(fixtureMillId())).orElseThrow());
    }

    @Test
    void administratorReceives404ForUnknownUsersAnd400ForInvalidIds() throws Exception {
        mvc.perform(get("/api/v1/users/2147483647").header("Authorization", bearer(administratorToken))
                .header("Accept-Language", "es")).andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("Usuario no encontrado"));
        mvc.perform(put("/api/v1/users/2147483647/role").header("Authorization", bearer(administratorToken))
                .contentType(MediaType.APPLICATION_JSON).content("{\"role\":\"OPERATOR\"}"))
                .andExpect(status().isNotFound());
        mvc.perform(get("/api/v1/users/0").header("Authorization", bearer(administratorToken)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void administratorCanDiscoverTheThreeAllowedRoles() throws Exception {
        mvc.perform(get("/api/v1/roles").header("Authorization", bearer(administratorToken)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(3))
                .andExpect(jsonPath("$[0].name").value("ADMINISTRATOR"))
                .andExpect(jsonPath("$[1].name").value("TECHNICIAN"))
                .andExpect(jsonPath("$[2].name").value("OPERATOR"));
    }

    private User account(Role role) {
        return users.save(new User(null, new EmailAddress(UUID.randomUUID() + "@example.test"),
                new PasswordHash(hashing.encode("ExistingOnly123!")), new UserProfile("Existing staff"),
                fixtureMembership(role), AccountStatus.ACTIVE));
    }

    private String token(User user) {
        return tokens.issue(new AuthenticatedPrincipal(user.getId().value(), fixtureMillId(), user.roleIn(new MillId(fixtureMillId())).orElseThrow().value()));
    }

    private String bearer(String token) { return "Bearer " + token; }

    private String registration(String email, String role) {
        return """
                {"email":"%s","password":"StaffOnly123!","fullName":"Staff member","role":"%s"}
                """.formatted(email, role);
    }
}

