package com.molinex.platform.commercial.infrastructure.persistence.jpa.entities;
import jakarta.persistence.*;
import lombok.*;
import java.time.Instant;
/** Receipt is committed atomically with the subscription update. No payment payload is retained. */
@Entity @Table(name="payment_event_receipts") @Getter @Setter @NoArgsConstructor
public class PaymentEventReceiptPersistenceEntity {
    @Id @Column(length=255) private String eventId;
    @Column(nullable=false,length=36,updatable=false) private String correlationKey;
    @Column(nullable=false,updatable=false) private Instant processedAt;
}
