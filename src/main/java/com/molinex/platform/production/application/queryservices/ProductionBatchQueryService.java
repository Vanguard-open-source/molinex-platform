package com.molinex.platform.production.application.queryservices;
import com.molinex.platform.production.domain.model.aggregates.ProductionBatch;
import com.molinex.platform.production.domain.model.queries.GetAllProductionBatchesQuery;
import com.molinex.platform.production.domain.model.queries.GetProductionBatchByIdQuery;
import java.util.List;
import java.util.Optional;

public interface ProductionBatchQueryService {
    List<ProductionBatch> handle(GetAllProductionBatchesQuery query);
    Optional<ProductionBatch> handle(GetProductionBatchByIdQuery query);
}
