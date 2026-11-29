package com.molinex.platform.shared;

import com.molinex.platform.shared.infrastructure.persistence.jpa.configuration.MillTenancyConfiguration;
import com.molinex.platform.shared.infrastructure.tenancy.MillContext;
import com.molinex.platform.shared.infrastructure.tenancy.MillScopeService;
import org.hibernate.cfg.MultiTenancySettings;
import org.hibernate.context.spi.CurrentTenantIdentifierResolver;
import org.junit.jupiter.api.Test;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.util.HashMap;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

class MillScopeTests {
    private final MillScopeService mills = new MillScopeService();

    @Test
    void anActiveTransactionCannotSwitchItsMillScope() {
        mills.run(101, () -> {
            TransactionSynchronizationManager.setActualTransactionActive(true);
            try {
                assertThrows(IllegalStateException.class,
                        () -> mills.run(202, () -> fail("Foreign scope must not execute")));
                assertEquals(101L, mills.requireMillId());
                mills.run(101, () -> assertEquals(101L, mills.requireMillId()));
            } finally {
                TransactionSynchronizationManager.setActualTransactionActive(false);
            }
        });
        assertTrue(MillContext.current().isEmpty());
    }

    @Test
    void restoresTheOuterScopeAfterAnInnerTaskFails() {
        mills.run(101, () -> {
            assertThrows(IllegalArgumentException.class, () -> mills.run(202, () -> {
                assertEquals(202L, mills.requireMillId());
                throw new IllegalArgumentException("Test failure");
            }));
            assertEquals(101L, mills.requireMillId());
        });
        assertTrue(mills.currentMillId().isEmpty());
    }

    @Test
    void hibernateResolvesTheSelectedMillAndOtherwiseUsesTheEmptyScope() {
        var properties = new HashMap<String, Object>();
        new MillTenancyConfiguration().millTenantIdentifier().customize(properties);
        var resolver = assertInstanceOf(CurrentTenantIdentifierResolver.class,
                properties.get(MultiTenancySettings.MULTI_TENANT_IDENTIFIER_RESOLVER));

        assertEquals(0L, resolver.resolveCurrentTenantIdentifier());
        mills.run(101, () -> assertEquals(101L, resolver.resolveCurrentTenantIdentifier()));
        assertTrue(resolver.validateExistingCurrentSessions());
        assertEquals(0L, resolver.resolveCurrentTenantIdentifier());
    }
}
