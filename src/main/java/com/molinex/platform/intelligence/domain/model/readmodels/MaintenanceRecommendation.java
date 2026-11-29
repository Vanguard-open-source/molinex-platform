package com.molinex.platform.intelligence.domain.model.readmodels;
import com.molinex.platform.intelligence.domain.model.valueobjects.AlertPriority;
public record MaintenanceRecommendation(Long machineId, Long anomalyId, String variableName,
                                        String suggestedAction, AlertPriority priority) {}

