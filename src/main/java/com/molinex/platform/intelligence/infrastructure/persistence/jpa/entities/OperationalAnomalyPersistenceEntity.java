package com.molinex.platform.intelligence.infrastructure.persistence.jpa.entities;
import com.molinex.platform.shared.infrastructure.persistence.jpa.entities.MillScopedPersistenceEntity;
import com.molinex.platform.intelligence.domain.model.valueobjects.*;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;
import lombok.*;
@Entity @Table(name = "operational_anomalies", uniqueConstraints = @UniqueConstraint(name = "uq_anomaly_reading", columnNames = "reading_id"))
@Getter @Setter @NoArgsConstructor
public class OperationalAnomalyPersistenceEntity extends MillScopedPersistenceEntity {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @Version private Long version;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "reading_id", nullable = false)
    private OperationalReadingPersistenceEntity reading;
    @Column(nullable = false, precision = 18, scale = 4) private BigDecimal minimumValue;
    @Column(nullable = false, precision = 18, scale = 4) private BigDecimal maximumValue;
    @Column(nullable = false) private Instant detectedAt;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 20) private AnomalyStatus status;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 20) private AlertPriority priority;
    @Column(nullable = false, length = 1000) private String recommendation;
    @Column(nullable = false) private boolean attentionRequired;
}
