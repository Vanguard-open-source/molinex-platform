package com.molinex.platform.shared;

import com.molinex.platform.iam.application.internal.outboundservices.hashing.HashingService;
import com.molinex.platform.iam.application.internal.outboundservices.tokens.TokenService;
import com.molinex.platform.iam.domain.model.aggregates.User;
import com.molinex.platform.iam.domain.model.valueobjects.*;
import com.molinex.platform.iam.domain.repositories.UserRepository;
import com.molinex.platform.iam.interfaces.acl.AuthenticatedPrincipal;
import jakarta.servlet.Filter;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.DefaultMockMvcBuilder;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
import java.util.UUID;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

/** Exercise business integration tests with real signed JWTs and the actual registered filters. */
public final class SecurityTestRequests {
    public static final String TEST_SECRET = "public-test-only-signing-key-for-molinex-security-integration-tests";
    private SecurityTestRequests() {}

    private static DefaultMockMvcBuilder builder(WebApplicationContext context) {
        return MockMvcBuilders.webAppContextSetup(context)
                .addFilters(context.getBeanProvider(Filter.class).orderedStream().toArray(Filter[]::new));
    }

    public static String provisionOwner(WebApplicationContext context,String email,String password,String fullName,String millName,String companyName) {
        var result=context.getBean(com.molinex.platform.iam.application.commandservices.MillCommandService.class)
          .handle(new com.molinex.platform.iam.domain.model.commands.RegisterMillOwnerCommand(email,password,fullName,millName,companyName));
        if(result.isFailure())throw new IllegalStateException("Test fixture failed: "+result.error());
        var owner=result.toOptional().orElseThrow();
        return "{\"userId\":"+owner.userId().value()+",\"millId\":"+owner.millId().value()+"}";
    }

    public static MockMvc anonymous(WebApplicationContext context) {
        return builder(context).build();
    }

    public static MockMvc authenticated(WebApplicationContext context) {
        var users = context.getBean(UserRepository.class);
        var hashing = context.getBean(HashingService.class);
        var user = users.save(new User(null, new EmailAddress(UUID.randomUUID() + "@example.test"),
                new PasswordHash(hashing.encode("integration-password")),
                new UserProfile("Integration administrator"), MillScopedIntegrationTest.fixtureMembership(Role.ADMINISTRATOR), AccountStatus.ACTIVE));
        var token = context.getBean(TokenService.class)
                .issue(new AuthenticatedPrincipal(user.getId().value(), user.getMemberships().getFirst().millId().value(), user.getMemberships().getFirst().role().value()));
        return builder(context).defaultRequest(get("/").header("Authorization", "Bearer " + token)).build();
    }
}
