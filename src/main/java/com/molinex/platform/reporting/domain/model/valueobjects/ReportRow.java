package com.molinex.platform.reporting.domain.model.valueobjects;
import java.util.*;
public record ReportRow(Map<String,String> dimensions, List<MetricValue> metrics) {
    public ReportRow { dimensions=Map.copyOf(dimensions); metrics=List.copyOf(metrics); }
}
