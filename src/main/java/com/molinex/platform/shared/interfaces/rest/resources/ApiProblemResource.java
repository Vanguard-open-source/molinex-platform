package com.molinex.platform.shared.interfaces.rest.resources;
import io.swagger.v3.oas.annotations.media.Schema;
import java.net.URI;
import java.util.List;
/** Documentation model for ProblemDetail's flattened JSON representation. */
public record ApiProblemResource(
    @Schema(example="/api/v1/errors/validation-error") URI type,
    @Schema(example="Validation Error") String title,
    @Schema(example="400") int status,
    @Schema(example="Validation failed") String detail,
    @Schema(example="/api/v1/production-records/1") URI instance,
    @Schema(example="VALIDATION_ERROR") String code,
    @Schema(example="Field batchId: must be greater than 0") String details,
    List<InvalidParameter> invalidParams) {
    public record InvalidParameter(@Schema(example="batchId") String field,
                                   @Schema(example="must be greater than 0") String message) {}
}
