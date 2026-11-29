package com.molinex.platform.reporting.infrastructure.persistence.jpa.entities;
import com.molinex.platform.shared.infrastructure.persistence.jpa.entities.MillScopedPersistenceEntity;
import com.molinex.platform.reporting.domain.model.valueobjects.ReportCategory;
import jakarta.persistence.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import lombok.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.Map;
@Entity
@Table(name="metric_projections",
       uniqueConstraints=@UniqueConstraint(name="uq_projection_mill_source_metric",columnNames={"mill_id","source_context","source_aggregate_id","metric_name"}),
       indexes={@Index(name="ix_projection_time",columnList="measured_at"),@Index(name="ix_projection_category_time",columnList="category,measured_at")})
@Getter @Setter @NoArgsConstructor
public class MetricProjectionPersistenceEntity extends MillScopedPersistenceEntity {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
    @Version private Long version;
    @Column(name="source_context",nullable=false,length=100) private String sourceContext;
    @Column(name="source_aggregate_id",nullable=false) private Long sourceAggregateId;
    @Enumerated(EnumType.STRING) @Column(nullable=false,length=20) private ReportCategory category;
    @Column(name="metric_name",nullable=false,length=100) private String metricName;
    @Column(name="metric_value",nullable=false,precision=24,scale=4) private BigDecimal metricValue;
    @Column(nullable=false,length=30) private String unit;
    @Column(name="measured_at",nullable=false) private Instant measuredAt;
    @Column(nullable=false) private Instant lastEventAt;
    @JdbcTypeCode(SqlTypes.JSON) @Column(name="dimensions_json",nullable=false) private Map<String,String> dimensions;
}
