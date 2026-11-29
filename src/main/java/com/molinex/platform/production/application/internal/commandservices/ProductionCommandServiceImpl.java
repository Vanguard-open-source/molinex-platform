package com.molinex.platform.production.application.internal.commandservices;

import com.molinex.platform.production.application.commandservices.ProductionCommandService;
import com.molinex.platform.production.domain.model.aggregates.ProductionBatch;
import com.molinex.platform.production.domain.model.commands.RegisterProductionBatchCommand;
import com.molinex.platform.production.domain.model.valueobjects.BatchCode;
import com.molinex.platform.production.domain.model.valueobjects.BatchRegistrationDateTime;
import com.molinex.platform.production.domain.model.valueobjects.ProductionBatchId;
import com.molinex.platform.production.domain.model.valueobjects.RawMaterialReceptionId;
import com.molinex.platform.production.domain.repositories.ProductionBatchRepository;
import com.molinex.platform.production.domain.repositories.RawMaterialReceptionRepository;
import com.molinex.platform.shared.application.result.ApplicationError;
import com.molinex.platform.shared.application.result.Result;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

@Service
public class ProductionCommandServiceImpl implements ProductionCommandService {
    private final RawMaterialReceptionRepository receptions;
    private final ProductionBatchRepository batches;
    private final TransactionTemplate transactions;

    public ProductionCommandServiceImpl(RawMaterialReceptionRepository receptions,
            ProductionBatchRepository batches, TransactionTemplate transactions) {
        this.receptions = receptions;
        this.batches = batches;
        this.transactions = transactions;
    }

    @Override
    public Result<ProductionBatchId, ApplicationError> handle(RegisterProductionBatchCommand command) {
        if (command == null) return invalid("command", "validation.production-batch.command.required");
        if (command.code() == null || command.code().isBlank()) return invalid("code", "validation.batch-code.required");
        if (command.code().length() > 50) return invalid("code", "validation.batch-code.length");
        if (command.receptionId() == null || command.receptionId() <= 0)
            return invalid("receptionId", "validation.raw-material-reception-id.positive");
        if (command.registeredAt() == null)
            return invalid("registeredAt", "validation.production-batch.registered-at.required");

        try {
            return transactions.execute(status -> register(command));
        } catch (DataIntegrityViolationException exception) {
            return Result.failure(ApplicationError.conflict("ProductionBatch", "error.production-batch-data-conflict.message"));
        }
    }

    private Result<ProductionBatchId, ApplicationError> register(RegisterProductionBatchCommand command) {
        var receptionId = new RawMaterialReceptionId(command.receptionId());
        if (!receptions.existsById(receptionId))
            return Result.failure(ApplicationError.notFound("RawMaterialReception", receptionId.value().toString()));
        var code = new BatchCode(command.code());
        if (batches.existsByCode(code))
            return Result.failure(ApplicationError.conflict("ProductionBatch", "error.production-batch-code-conflict.message"));
        var batch = ProductionBatch.register(code, receptionId, new BatchRegistrationDateTime(command.registeredAt()));
        var saved = batches.save(batch);
        return Result.success(saved.id());
    }

    private Result<ProductionBatchId, ApplicationError> invalid(String field, String key) {
        return Result.failure(ApplicationError.validationError(field, key));
    }
}
