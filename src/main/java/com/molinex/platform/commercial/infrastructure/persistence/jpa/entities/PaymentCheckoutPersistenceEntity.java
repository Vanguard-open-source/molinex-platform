package com.molinex.platform.commercial.infrastructure.persistence.jpa.entities;
import jakarta.persistence.*;
import lombok.*;
import java.time.Instant;
/** Global integration routing index; business subscription reads remain tenant-scoped. */
@Entity @Table(name="subscription_checkouts", uniqueConstraints=@UniqueConstraint(name="uq_checkout_subscription",columnNames={"mill_id","subscription_id"}))
@Getter @Setter @NoArgsConstructor
public class PaymentCheckoutPersistenceEntity {
    @Id @Column(length=36) private String correlationKey;
    @Column(nullable=false,updatable=false) private Long millId;
    @Column(nullable=false,updatable=false) private Long subscriptionId;
    @Column(nullable=false,updatable=false) private Instant createdAt;
    @Column(unique=true,length=255) private String sessionId;
    @Column(length=4096) private String url;
    private Instant expiresAt;
}
