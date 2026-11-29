package com.molinex.platform.iam.interfaces.rest.resources;
import jakarta.validation.constraints.*;
import io.swagger.v3.oas.annotations.media.Schema;
@Schema(description = "Register the administrator and mill using a webhook-confirmed paid purchase and its private recovery token")
public record RegisterMillOwnerResource(
    @NotBlank(message = "{validation.not-blank}") @Email(message = "{validation.email}") @Size(max = 254, message = "{validation.size}") String email,
    @NotBlank(message = "{validation.not-blank}") @Schema(accessMode = Schema.AccessMode.WRITE_ONLY) String password,
    @NotBlank(message = "{validation.not-blank}") @Size(max = 150, message = "{validation.size}") String fullName,
    @NotBlank(message = "{validation.not-blank}") @Size(max = 150, message = "{validation.size}") String millName,
    @NotBlank(message = "{validation.not-blank}") @Size(max = 150, message = "{validation.size}") String companyName,
    @NotNull java.util.UUID purchaseId,
    @NotBlank @Schema(accessMode = Schema.AccessMode.WRITE_ONLY) String purchaseToken
) {}

