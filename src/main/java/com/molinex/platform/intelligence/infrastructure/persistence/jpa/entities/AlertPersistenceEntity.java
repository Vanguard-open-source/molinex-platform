package com.molinex.platform.intelligence.infrastructure.persistence.jpa.entities;
import com.molinex.platform.shared.infrastructure.persistence.jpa.entities.MillScopedPersistenceEntity;
import com.molinex.platform.intelligence.domain.model.valueobjects.*;
import jakarta.persistence.*;
import java.time.Instant;
import lombok.*;
@Entity @Table(name = "alerts", uniqueConstraints = @UniqueConstraint(name = "uq_alert_anomaly", columnNames = "anomaly_id"))
@Getter @Setter @NoArgsConstructor
public class AlertPersistenceEntity extends MillScopedPersistenceEntity {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @Version private Long version;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "anomaly_id", nullable = false)
    private OperationalAnomalyPersistenceEntity anomaly;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 20) private AlertPriority priority;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 20) private AlertStatus status;
    @Column(nullable = false) private Instant generatedAt;
}
