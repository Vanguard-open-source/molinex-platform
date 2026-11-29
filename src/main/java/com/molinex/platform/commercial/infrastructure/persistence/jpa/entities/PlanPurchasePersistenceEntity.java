package com.molinex.platform.commercial.infrastructure.persistence.jpa.entities;
import com.molinex.platform.commercial.domain.model.valueobjects.PurchaseState;
import com.molinex.platform.commercial.infrastructure.persistence.jpa.embeddables.PlanContractPersistenceEmbeddable;
import jakarta.persistence.*;
import lombok.*;
import java.time.Instant;
@Entity @Table(name="plan_purchases") @Getter @Setter @NoArgsConstructor
public class PlanPurchasePersistenceEntity {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
 @Column(nullable=false,unique=true,length=36,updatable=false) private String publicId;
 @Version private Long version;
 @Column(unique=true,length=254) private String reservedEmail;
 @Column(nullable=false,length=254,updatable=false) private String email;
 @Column(nullable=false,length=64,updatable=false) private String tokenHash;
 @Embedded private PlanContractPersistenceEmbeddable contract;
 @Column(nullable=false,updatable=false) private Instant createdAt;
 @Enumerated(EnumType.STRING) @Column(nullable=false,length=25) private PurchaseState state;
 @Column(unique=true) private String sessionId;
 @Column(length=2048) private String checkoutUrl;
 private Instant expiresAt;
 private Long millId;
 private Long userId;
}
