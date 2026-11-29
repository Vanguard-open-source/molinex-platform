package com.molinex.platform.production.application.commandservices;

import com.molinex.platform.production.domain.model.aggregates.ProductionRecord;
import com.molinex.platform.production.domain.model.valueobjects.ProductionRecordId;
import com.molinex.platform.production.domain.model.commands.RecordProductionInformationCommand;
import com.molinex.platform.production.domain.model.commands.UpdateProductionInformationCommand;
import com.molinex.platform.shared.application.result.ApplicationError;
import com.molinex.platform.shared.application.result.Result;

public interface ProductionRecordCommandService {

    Result<ProductionRecordId, ApplicationError> handle(RecordProductionInformationCommand command);

    Result<ProductionRecord, ApplicationError> handle(UpdateProductionInformationCommand command);
}
