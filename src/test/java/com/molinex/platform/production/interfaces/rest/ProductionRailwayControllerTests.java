package com.molinex.platform.production.interfaces.rest;

import com.molinex.platform.production.application.commandservices.ProductionCommandService;
import com.molinex.platform.production.application.queryservices.ProductionBatchQueryService;
import com.molinex.platform.production.domain.model.queries.GetProductionBatchByIdQuery;
import com.molinex.platform.production.domain.model.valueobjects.ProductionBatchId;
import com.molinex.platform.production.interfaces.rest.resources.RegisterProductionBatchResource;
import com.molinex.platform.shared.application.result.ApplicationError;
import com.molinex.platform.shared.application.result.Result;
import org.junit.jupiter.api.Test;
import org.springframework.http.ProblemDetail;
import java.time.Instant;
import java.util.Optional;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.any;

class ProductionRailwayControllerTests {
    private final ProductionCommandService commands = mock(ProductionCommandService.class);
    private final ProductionBatchQueryService queries = mock(ProductionBatchQueryService.class);
    private final ProductionBatchesController controller = new ProductionBatchesController(commands, queries);
    private final RegisterProductionBatchResource request =
            new RegisterProductionBatchResource("BATCH-TEST", 1L, Instant.parse("2026-11-27T10:00:00Z"));

    @Test
    void rejectedCommandDoesNotRefetchOrBuildALocation() {
        when(commands.handle(any())).thenReturn(Result.failure(ApplicationError.conflict("ProductionBatch", "duplicate")));
        var response = controller.create(request, "en");
        assertEquals(409, response.getStatusCode().value());
        assertEquals("PRODUCTIONBATCH_CONFLICT", ((ProblemDetail) response.getBody()).getProperties().get("code"));
        assertNull(response.getHeaders().getLocation());
        verifyNoInteractions(queries);
    }

    @Test
    void missingResourceAfterSuccessfulCommandReturns404InsteadOfThrowing() {
        when(commands.handle(any())).thenReturn(Result.success(new ProductionBatchId(12L)));
        when(queries.handle(new GetProductionBatchByIdQuery(12L))).thenReturn(Optional.empty());
        var response = controller.create(request, "en");
        assertEquals(404, response.getStatusCode().value());
        assertEquals("PRODUCTIONBATCH_NOT_FOUND", ((ProblemDetail) response.getBody()).getProperties().get("code"));
        assertNull(response.getHeaders().getLocation());
    }
}
