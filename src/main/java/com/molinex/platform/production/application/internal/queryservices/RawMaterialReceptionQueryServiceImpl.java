package com.molinex.platform.production.application.internal.queryservices;
import com.molinex.platform.production.application.queryservices.RawMaterialReceptionQueryService;
import com.molinex.platform.production.domain.model.aggregates.RawMaterialReception;
import com.molinex.platform.production.domain.model.queries.GetAllRawMaterialReceptionsQuery;
import com.molinex.platform.production.domain.model.queries.GetRawMaterialReceptionByIdQuery;
import com.molinex.platform.production.domain.model.valueobjects.RawMaterialReceptionId;
import com.molinex.platform.production.domain.repositories.RawMaterialReceptionRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;
import java.util.Optional;

@Service
@Transactional(readOnly = true)
public class RawMaterialReceptionQueryServiceImpl implements RawMaterialReceptionQueryService {
    private final RawMaterialReceptionRepository repository;
    public RawMaterialReceptionQueryServiceImpl(RawMaterialReceptionRepository repository) { this.repository = repository; }
    @Override public List<RawMaterialReception> handle(GetAllRawMaterialReceptionsQuery query) { return repository.findAll(); }
    @Override public Optional<RawMaterialReception> handle(GetRawMaterialReceptionByIdQuery query) {
        return repository.findById(new RawMaterialReceptionId(query.id()));
    }
}
