package com.molinex.platform.production.interfaces.rest.resources;

import java.time.Instant;

public record ProductionBatchResource(@io.swagger.v3.oas.annotations.media.Schema(example="1") Long id, @io.swagger.v3.oas.annotations.media.Schema(example="MCH-001") String code, @io.swagger.v3.oas.annotations.media.Schema(example="1") Long receptionId, @io.swagger.v3.oas.annotations.media.Schema(example="2026-11-27T10:00:00Z") Instant registeredAt) {
}
