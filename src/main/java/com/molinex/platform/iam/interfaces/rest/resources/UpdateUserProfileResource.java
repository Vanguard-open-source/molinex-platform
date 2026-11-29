package com.molinex.platform.iam.interfaces.rest.resources;

import com.fasterxml.jackson.annotation.JsonAnySetter;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record UpdateUserProfileResource(
        @NotBlank(message = "{validation.not-blank}")
        @Size(max = 150, message = "{validation.size}")
        @Schema(example = "Ana Perez") String fullName
) {
    @JsonAnySetter
    public void rejectOtherFields(String field, Object value) {
        throw new IllegalArgumentException("validation.user-profile.allowed-fields");
    }
}

