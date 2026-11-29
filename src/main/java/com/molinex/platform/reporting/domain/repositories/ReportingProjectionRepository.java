package com.molinex.platform.reporting.domain.repositories;
import com.molinex.platform.reporting.domain.model.projections.MetricProjection;
import com.molinex.platform.reporting.domain.model.valueobjects.*;
import java.util.List;
public interface ReportingProjectionRepository {
    void upsert(MetricProjection projection);
    List<MetricProjection> findMetrics(DateRange period);
}
