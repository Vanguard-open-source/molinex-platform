package com.molinex.platform.commercial.interfaces.rest.resources;
import com.fasterxml.jackson.annotation.JsonAnySetter;
import io.swagger.v3.oas.annotations.media.Schema;
@Schema(example="{}",additionalProperties=Schema.AdditionalPropertiesValue.FALSE)
public record RequestCheckoutResource() {
    @JsonAnySetter public void rejectServerFields(String name,Object value) {
        throw new IllegalArgumentException("validation.checkout.server-fields");
    }
}
