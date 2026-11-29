package com.molinex.platform.commercial.infrastructure.configuration;
import com.molinex.platform.commercial.domain.model.valueobjects.*;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;
import lombok.Getter;
import lombok.Setter;
import java.math.BigDecimal;
import java.util.*;

@Component @ConfigurationProperties(prefix = "molinex.commercial") @Getter @Setter
public class PlanCatalogProperties {
    private Map<PlanCode, PriceConfiguration> prices = new EnumMap<>(PlanCode.class);
    @Getter @Setter
    public static class PriceConfiguration {
        private BigDecimal amount;
        private String currency;
        private BillingPeriod billingPeriod;
        public PlanPrice toDomain() {
            return new PlanPrice(amount, currency, billingPeriod);
        }
    }
}

