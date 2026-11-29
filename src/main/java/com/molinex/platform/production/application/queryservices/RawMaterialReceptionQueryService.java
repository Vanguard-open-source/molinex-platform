package com.molinex.platform.production.application.queryservices;
import com.molinex.platform.production.domain.model.aggregates.RawMaterialReception;
import com.molinex.platform.production.domain.model.queries.GetAllRawMaterialReceptionsQuery;
import com.molinex.platform.production.domain.model.queries.GetRawMaterialReceptionByIdQuery;
import java.util.List;
import java.util.Optional;

public interface RawMaterialReceptionQueryService {
    List<RawMaterialReception> handle(GetAllRawMaterialReceptionsQuery query);
    Optional<RawMaterialReception> handle(GetRawMaterialReceptionByIdQuery query);
}
