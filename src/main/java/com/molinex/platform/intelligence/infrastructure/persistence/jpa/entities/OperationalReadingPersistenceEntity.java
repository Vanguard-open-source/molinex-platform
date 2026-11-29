package com.molinex.platform.intelligence.infrastructure.persistence.jpa.entities;
import com.molinex.platform.shared.infrastructure.persistence.jpa.entities.MillScopedPersistenceEntity;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;
import lombok.*;
@Entity @Table(name = "operational_readings", indexes = @Index(name = "ix_readings_machine_time", columnList = "machine_id,recorded_at"))
@Getter @Setter @NoArgsConstructor
public class OperationalReadingPersistenceEntity extends MillScopedPersistenceEntity {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @Column(name = "machine_id", nullable = false) private Long machineId;
    @Column(name = "variable_name", nullable = false, length = 100) private String variableName;
    @Column(name = "measurement_value", nullable = false, precision = 18, scale = 4) private BigDecimal measurementValue;
    @Column(name = "unit_symbol", nullable = false, length = 30) private String unitSymbol;
    @Column(name = "recorded_at", nullable = false) private Instant recordedAt;
}
