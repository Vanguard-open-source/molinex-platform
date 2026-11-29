package com.molinex.platform.shared.infrastructure.persistence.jpa.configuration;

import com.molinex.platform.shared.infrastructure.tenancy.MillContext;
import org.hibernate.cfg.MultiTenancySettings;
import org.hibernate.context.spi.CurrentTenantIdentifierResolver;
import org.springframework.boot.hibernate.autoconfigure.HibernatePropertiesCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class MillTenancyConfiguration {
    @Bean
    public HibernatePropertiesCustomizer millTenantIdentifier() {
        return properties -> properties.put(MultiTenancySettings.MULTI_TENANT_IDENTIFIER_RESOLVER,
                new CurrentTenantIdentifierResolver<Long>() {
                    @Override public Long resolveCurrentTenantIdentifier() { return MillContext.current().orElse(0L); }
                    @Override public boolean validateExistingCurrentSessions() { return true; }
                });
    }
}

