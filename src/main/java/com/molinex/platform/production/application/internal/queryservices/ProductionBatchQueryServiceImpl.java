package com.molinex.platform.production.application.internal.queryservices;
import com.molinex.platform.production.application.queryservices.ProductionBatchQueryService;
import com.molinex.platform.production.domain.model.aggregates.ProductionBatch;
import com.molinex.platform.production.domain.model.queries.GetAllProductionBatchesQuery;
import com.molinex.platform.production.domain.model.queries.GetProductionBatchByIdQuery;
import com.molinex.platform.production.domain.model.valueobjects.ProductionBatchId;
import com.molinex.platform.production.domain.repositories.ProductionBatchRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;
import java.util.Optional;

@Service
@Transactional(readOnly = true)
public class ProductionBatchQueryServiceImpl implements ProductionBatchQueryService {
    private final ProductionBatchRepository repository;
    public ProductionBatchQueryServiceImpl(ProductionBatchRepository repository) { this.repository = repository; }
    @Override public List<ProductionBatch> handle(GetAllProductionBatchesQuery query) { return repository.findAvailable(); }
    @Override public Optional<ProductionBatch> handle(GetProductionBatchByIdQuery query) {
        return repository.findById(new ProductionBatchId(query.id()));
    }
}
