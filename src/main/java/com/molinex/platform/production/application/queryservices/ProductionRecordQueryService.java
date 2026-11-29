package com.molinex.platform.production.application.queryservices;

import com.molinex.platform.production.domain.model.aggregates.ProductionRecord;
import com.molinex.platform.production.domain.model.queries.GetProductionProcessesQuery;
import com.molinex.platform.production.domain.model.queries.GetProductionHistoryQuery;
import com.molinex.platform.production.domain.model.queries.GetProductionRecordByIdQuery;
import java.util.List;
import java.util.Optional;

public interface ProductionRecordQueryService {
    List<ProductionRecord> handle(GetProductionProcessesQuery query);
    List<ProductionRecord> handle(GetProductionHistoryQuery query);
    Optional<ProductionRecord> handle(GetProductionRecordByIdQuery query);
}
