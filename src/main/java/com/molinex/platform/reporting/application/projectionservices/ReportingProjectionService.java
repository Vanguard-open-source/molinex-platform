package com.molinex.platform.reporting.application.projectionservices;
import com.molinex.platform.shared.interfaces.events.PublishedMetricEvent;
public interface ReportingProjectionService { void handle(PublishedMetricEvent event); }
