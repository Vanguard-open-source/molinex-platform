package com.molinex.platform.production.application.internal.queryservices;

import com.molinex.platform.production.application.queryservices.ProductionRecordQueryService;
import com.molinex.platform.production.domain.model.aggregates.ProductionRecord;
import com.molinex.platform.production.domain.model.queries.GetProductionProcessesQuery;
import com.molinex.platform.production.domain.model.queries.GetProductionHistoryQuery;
import com.molinex.platform.production.domain.model.queries.GetProductionRecordByIdQuery;
import com.molinex.platform.production.domain.model.valueobjects.ProductionBatchId;
import com.molinex.platform.production.domain.model.valueobjects.ProductionRecordId;
import com.molinex.platform.production.domain.repositories.ProductionRecordRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;
import java.util.Optional;

@Service
@Transactional(readOnly = true)
public class ProductionRecordQueryServiceImpl implements ProductionRecordQueryService {
    private final ProductionRecordRepository records;
    public ProductionRecordQueryServiceImpl(ProductionRecordRepository records) { this.records = records; }
    @Override public List<ProductionRecord> handle(GetProductionProcessesQuery query) {
        return records.findProcesses(query.batchId() == null ? null : new ProductionBatchId(query.batchId()));
    }
    @Override public List<ProductionRecord> handle(GetProductionHistoryQuery query) {
        return records.findHistory(query.from(), query.to());
    }
    @Override public Optional<ProductionRecord> handle(GetProductionRecordByIdQuery query) {
        return records.findById(new ProductionRecordId(query.id()));
    }
}
