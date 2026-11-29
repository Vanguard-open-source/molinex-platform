package com.molinex.platform.intelligence.interfaces.rest.resources;
import com.molinex.platform.intelligence.domain.model.valueobjects.AlertPriority;
public record MaintenanceRecommendationResource(Long machineId, Long anomalyId, String variableName,
                                               String suggestedAction, AlertPriority priority) {}
