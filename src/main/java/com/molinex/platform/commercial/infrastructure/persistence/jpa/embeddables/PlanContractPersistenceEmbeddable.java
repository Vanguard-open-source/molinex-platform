package com.molinex.platform.commercial.infrastructure.persistence.jpa.embeddables;
import com.molinex.platform.commercial.domain.model.valueobjects.*;
import com.molinex.platform.commercial.infrastructure.persistence.jpa.converters.PlanFeaturesPersistenceConverter;
import jakarta.persistence.*;
import lombok.*;
import java.math.BigDecimal;
import java.util.Set;

@Embeddable @Getter @Setter @NoArgsConstructor
public class PlanContractPersistenceEmbeddable {
    @Enumerated(EnumType.STRING) @Column(nullable = false, updatable = false, length = 30) private PlanCode planCode;
    @Column(nullable = false, updatable = false, precision = 19, scale = 4) private BigDecimal amount;
    @Column(nullable = false, updatable = false, length = 3) private String currency;
    @Enumerated(EnumType.STRING) @Column(nullable = false, updatable = false, length = 15) private BillingPeriod billingPeriod;
    @Convert(converter = PlanFeaturesPersistenceConverter.class) @Column(nullable = false, updatable = false, length = 1000) private Set<PlanFeature> features;
}

