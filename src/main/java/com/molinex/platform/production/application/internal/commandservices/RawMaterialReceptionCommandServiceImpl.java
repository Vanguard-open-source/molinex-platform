package com.molinex.platform.production.application.internal.commandservices;

import com.molinex.platform.production.application.commandservices.RawMaterialReceptionCommandService;
import com.molinex.platform.production.domain.model.aggregates.RawMaterialReception;
import com.molinex.platform.production.domain.model.valueobjects.RawMaterialReceptionId;
import com.molinex.platform.production.domain.model.commands.RecordRawMaterialReceptionCommand;
import com.molinex.platform.production.domain.model.valueobjects.MaterialOrigin;
import com.molinex.platform.production.domain.model.valueobjects.Supplier;
import com.molinex.platform.production.domain.repositories.RawMaterialReceptionRepository;
import com.molinex.platform.productionqualitysharedkernel.domain.model.valueobjects.Weight;
import com.molinex.platform.shared.application.result.ApplicationError;

import com.molinex.platform.shared.application.result.Result;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class RawMaterialReceptionCommandServiceImpl implements RawMaterialReceptionCommandService {

    private final RawMaterialReceptionRepository repository;

    public RawMaterialReceptionCommandServiceImpl(RawMaterialReceptionRepository repository) {
        this.repository = repository;
    }

    @Override
    @Transactional
    public Result<RawMaterialReceptionId, ApplicationError> handle(RecordRawMaterialReceptionCommand command) {
        if (command == null) {
            return invalidReception("validation.raw-material-reception.command.required");
        }

        RawMaterialReception reception;
        try {
            reception = new RawMaterialReception(null, command.receivedAt(), new Supplier(command.supplierName()),
                    new MaterialOrigin(command.originDescription()), new Weight(command.quantityValue(), command.quantityUnit()));
        } catch (IllegalArgumentException exception) {
            return invalidReception(exception.getMessage());
        }

        var savedReception = repository.save(reception);
        return Result.success(savedReception.getId());
    }

    private Result<RawMaterialReceptionId, ApplicationError> invalidReception(String message) {
        return Result.failure(ApplicationError.validationError("invalid-reception", message));
    }
}
