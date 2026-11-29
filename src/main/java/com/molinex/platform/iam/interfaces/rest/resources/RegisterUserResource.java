package com.molinex.platform.iam.interfaces.rest.resources;

import com.molinex.platform.iam.domain.model.valueobjects.Role;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.*;

public record RegisterUserResource(
        @NotBlank(message = "{validation.not-blank}") @Email(message = "{validation.email}")
        @Size(max = 254, message = "{validation.size}") @Schema(example = "operator@example.test") String email,
        @NotBlank(message = "{validation.not-blank}") @Size(max = 72, message = "{validation.size}")
        @Schema(example = "ExampleOnly123!", accessMode = Schema.AccessMode.WRITE_ONLY) String password,
        @NotBlank(message = "{validation.not-blank}") @Size(max = 150, message = "{validation.size}")
        @Schema(example = "Ana Perez") String fullName,
        @NotNull(message = "{validation.not-null}") Role role
) {}

