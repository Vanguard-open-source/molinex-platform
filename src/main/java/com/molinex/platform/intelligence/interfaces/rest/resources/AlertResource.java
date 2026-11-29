package com.molinex.platform.intelligence.interfaces.rest.resources;
import java.time.Instant;
import com.molinex.platform.intelligence.domain.model.valueobjects.*;
public record AlertResource(Long id, Long anomalyId, AlertPriority priority, AlertStatus status, Instant generatedAt) {}
