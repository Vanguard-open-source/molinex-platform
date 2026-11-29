package com.molinex.platform.shared;

import com.molinex.platform.iam.application.commandservices.MillCommandService;
import com.molinex.platform.iam.domain.model.commands.RegisterMillOwnerCommand;
import com.molinex.platform.iam.domain.model.valueobjects.*;
import com.molinex.platform.shared.infrastructure.tenancy.MillContext;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.AfterEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationContext;
import java.util.*;

/** Gives existing business integration tests an explicitly provisioned, isolated fixture mill. */
public abstract class MillScopedIntegrationTest {
    private static final Map<ApplicationContext, Long> FIXTURES = new WeakHashMap<>();
    @Autowired private ApplicationContext fixtureContext;
    private MillContext.Scope scope;

    @BeforeEach
    void selectFixtureMill() {
        long id;
        synchronized (FIXTURES) {
            id = FIXTURES.computeIfAbsent(fixtureContext, context -> {
                var result = context.getBean(MillCommandService.class).handle(new RegisterMillOwnerCommand(
                        UUID.randomUUID() + "@fixture.test", "FixtureOnly123!", "Fixture owner", "Fixture mill", "Fixture company"));
                if (!result.isSuccess()) throw new IllegalStateException("Fixture onboarding failed: " + result.error());
                return result.value().millId().value();
            });
        }
        scope = MillContext.open(id);
        if(provisionPaidOperationalPlan())PaidSubscriptionFixtures.enterprise(fixtureContext,id);
    }

    @AfterEach
    void clearFixtureMill() { if (scope != null) scope.close(); }

    protected static long fixtureMillId() { return MillContext.current().orElseThrow(); }
    protected boolean provisionPaidOperationalPlan() { return true; }

    public static List<MillMembership> fixtureMembership(Role role) {
        return List.of(new MillMembership(new MillId(fixtureMillId()), role));
    }
}
