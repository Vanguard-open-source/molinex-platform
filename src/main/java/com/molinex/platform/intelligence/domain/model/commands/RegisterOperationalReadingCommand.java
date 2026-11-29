package com.molinex.platform.intelligence.domain.model.commands;
public record RegisterOperationalReadingCommand(Long machineId, String variableName, java.math.BigDecimal value, String unitSymbol, java.time.Instant recordedAt) {}

