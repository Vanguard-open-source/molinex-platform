package com.molinex.platform.commercial.interfaces.rest.resources;
import com.molinex.platform.commercial.domain.model.valueobjects.PlanCode;
import com.fasterxml.jackson.annotation.JsonAnySetter;
import jakarta.validation.constraints.NotNull;
import io.swagger.v3.oas.annotations.media.Schema;
public record RequestSubscriptionResource(
        @NotNull(message = "{validation.not-null}") @Schema(example = "BASIC") PlanCode planCode) {
    @JsonAnySetter
    public void rejectServerOwnedFields(String field, Object value) {
        throw new IllegalArgumentException("validation.subscription.request.fields");
    }
}

