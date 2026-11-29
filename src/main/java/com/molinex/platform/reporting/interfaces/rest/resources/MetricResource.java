package com.molinex.platform.reporting.interfaces.rest.resources;
public record MetricResource(@io.swagger.v3.oas.annotations.media.Schema(example="processed-weight") String name, @io.swagger.v3.oas.annotations.media.Schema(example="900") java.math.BigDecimal value, @io.swagger.v3.oas.annotations.media.Schema(example="kg") String unit) {}
