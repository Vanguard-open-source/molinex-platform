package com.molinex.platform.commercial.infrastructure.persistence.jpa.entities;
import com.molinex.platform.commercial.domain.model.valueobjects.SubscriptionStatus;
import com.molinex.platform.commercial.infrastructure.persistence.jpa.embeddables.PlanContractPersistenceEmbeddable;
import com.molinex.platform.shared.infrastructure.persistence.jpa.entities.MillScopedPersistenceEntity;
import jakarta.persistence.*;
import lombok.*;
import java.time.Instant;

@Entity
@Table(name = "subscriptions", uniqueConstraints = @UniqueConstraint(name = "uq_subscription_mill_current", columnNames = {"mill_id", "current_slot"}),
       indexes = @Index(name = "ix_subscription_mill_requested", columnList = "mill_id,requested_at"))
@Getter @Setter @NoArgsConstructor
public class SubscriptionPersistenceEntity extends MillScopedPersistenceEntity {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @Version private Long version;
    @Embedded private PlanContractPersistenceEmbeddable contract;
    @Column(nullable = false, updatable = false) private Instant requestedAt;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 25) private SubscriptionStatus status;
    @Column(name = "current_slot") private Integer currentSlot;
    @Column(unique = true, length = 255) private String externalReference;
    private Instant periodStart;
    private Instant periodEnd;
    private Instant activatedAt;
    private Instant endedAt;
    private Instant cancellationEffectiveAt;
}

